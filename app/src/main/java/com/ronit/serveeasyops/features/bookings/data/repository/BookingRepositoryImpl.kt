package com.ronit.serveeasyops.features.bookings.data.repository

import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.map
import com.ronit.serveeasyops.core.analytics.AnalyticsLogger
import com.ronit.serveeasyops.core.common.IoDispatcher
import com.ronit.serveeasyops.core.error.AppError
import com.ronit.serveeasyops.core.network.toAppError
import com.ronit.serveeasyops.features.bookings.data.local.dao.BookingDao
import com.ronit.serveeasyops.features.bookings.data.local.dao.PendingStatusChangeDao
import com.ronit.serveeasyops.features.bookings.data.local.entity.PendingStatusChangeEntity
import com.ronit.serveeasyops.features.bookings.data.local.prefs.SyncPreferences
import com.ronit.serveeasyops.features.bookings.data.mapper.historyEntities
import com.ronit.serveeasyops.features.bookings.data.mapper.toDomain
import com.ronit.serveeasyops.features.bookings.data.mapper.toEntity
import com.ronit.serveeasyops.features.bookings.data.remote.BookingsApi
import com.ronit.serveeasyops.features.bookings.data.sync.SyncScheduler
import com.ronit.serveeasyops.features.bookings.domain.model.Booking
import com.ronit.serveeasyops.features.bookings.domain.model.BookingFilter
import com.ronit.serveeasyops.features.bookings.domain.model.BookingStatus
import com.ronit.serveeasyops.features.bookings.domain.model.DashboardCounts
import com.ronit.serveeasyops.features.bookings.domain.repository.BookingRepository
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import retrofit2.HttpException
@Singleton
class BookingRepositoryImpl @Inject constructor(
    private val api: BookingsApi,
    private val bookingDao: BookingDao,
    private val pendingDao: PendingStatusChangeDao,
    private val syncPreferences: SyncPreferences,
    private val syncScheduler: SyncScheduler,
    private val analytics: AnalyticsLogger,
    @IoDispatcher private val io: CoroutineDispatcher
) : BookingRepository {

    override fun pagedBookings(filter: BookingFilter): Flow<PagingData<Booking>> =
        Pager(PagingConfig(pageSize = PAGE_SIZE, enablePlaceholders = false)) {
            bookingDao.pagingSource(
                status = filter.status?.name,
                from = filter.from?.toEpochMilli(),
                to = filter.to?.toEpochMilli(),
                query = filter.query.trim()
            )
        }.flow.map { paging -> paging.map { it.toDomain() } }
    // TODO: add a RemoteMediator so scrolling past the cache fetches the next API page.

    override fun observeBooking(id: String): Flow<Booking?> =
        combine(bookingDao.observe(id), bookingDao.observeHistory(id)) { booking, history ->
            booking?.toDomain(history)
        }

    override fun observeTodayCounts(): Flow<DashboardCounts> {
        val (from, to) = todayRange()
        return bookingDao.observeCountsBetween(from, to).map { rows ->
            val byStatus = rows.associate { it.status to it.count }
            DashboardCounts(
                pending = byStatus[BookingStatus.PENDING.name] ?: 0,
                confirmed = byStatus[BookingStatus.CONFIRMED.name] ?: 0,
                inProgress = byStatus[BookingStatus.IN_PROGRESS.name] ?: 0
            )
        }
    }

    override fun observeTodayBookings(): Flow<List<Booking>> {
        val (from, to) = todayRange()
        return bookingDao.observeBetween(from, to).map { list -> list.map { it.toDomain() } }
    }

    override fun observeLastSyncedAt(): Flow<Instant?> = syncPreferences.lastSyncedAt

    override suspend fun refresh(): Result<Unit> = withContext(io) {
        runCatching {
            var page = 1
            var totalPages: Int
            val serverIds = mutableListOf<String>()
            do {
                val response = api.bookings(page = page)
                totalPages = response.totalPages
                serverIds += response.data.map { it.id }
                // Do not overwrite rows that still have an unsent local change.
                val pendingIds = pendingDao.all().map { it.bookingId }.toSet()
                bookingDao.upsert(response.data.filterNot { it.id in pendingIds }.map { it.toEntity() })
                page++
            } while (page <= totalPages && page <= MAX_REFRESH_PAGES)
            // Only prune when we saw every page, otherwise valid rows past the cap would be lost.
            if (totalPages <= MAX_REFRESH_PAGES) bookingDao.deleteAllExcept(serverIds)
            syncPreferences.markSynced()
        }.onFailure { analytics.recordNonFatal(it, "GET admin/bookings") }
            .recoverCatching { throw it.toAppError() }
    }

    override suspend fun refreshBooking(id: String): Result<Unit> = withContext(io) {
        runCatching {
            val dto = try {
                api.booking(id)
            } catch (e: HttpException) {
                // Deleted on the server: drop the stale local copy so the screen shows "not found".
                if (e.code() == 404 && pendingDao.get(id) == null) bookingDao.delete(id)
                throw e
            }
            if (pendingDao.get(id) == null) {
                bookingDao.replaceWithHistory(dto.toEntity(), dto.historyEntities())
            }
        }.onFailure { analytics.recordNonFatal(it, "GET admin/bookings/{id}") }
            .recoverCatching { throw it.toAppError() }
    }

    /**
     * Optimistic update: write to Room first (UI updates instantly), put the change in the
     * outbox, and let WorkManager deliver it when there is network. 409 handling and
     * rollback live in [com.ronit.serveeasyops.sync.StatusSyncWorker].
     */
    override suspend fun updateStatus(id: String, newStatus: BookingStatus): Result<Unit> = withContext(io) {
        runCatching {
            val current = bookingDao.get(id) ?: throw AppError.NotFound
            val existing = pendingDao.get(id)
            pendingDao.upsert(
                PendingStatusChangeEntity(
                    bookingId = id,
                    // Keep the original server status if changes are stacked while offline.
                    previousStatus = existing?.previousStatus ?: current.status,
                    targetStatus = newStatus.name,
                    createdAt = System.currentTimeMillis()
                )
            )
            bookingDao.updateStatus(id, newStatus.name, pendingSync = true)
            analytics.bookingStatusChanged(id, current.status, newStatus.name)
            syncScheduler.enqueueStatusSync()
        }
    }

    private fun todayRange(): Pair<Long, Long> {
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        return today.atStartOfDay(zone).toInstant().toEpochMilli() to
            today.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
    }

    private companion object {
        const val PAGE_SIZE = 20
        const val MAX_REFRESH_PAGES = 10
    }
}
