package com.ronit.serveeasyops.features.bookings.data.sync

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.ronit.serveeasyops.features.bookings.data.local.dao.BookingDao
import com.ronit.serveeasyops.features.bookings.data.local.dao.PendingStatusChangeDao
import com.ronit.serveeasyops.features.bookings.data.mapper.historyEntities
import com.ronit.serveeasyops.features.bookings.data.mapper.toEntity
import com.ronit.serveeasyops.features.bookings.data.remote.BookingsApi
import com.ronit.serveeasyops.features.bookings.data.remote.dto.StatusUpdateRequest
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.io.IOException
import retrofit2.HttpException
import timber.log.Timber
/**
 * Drains the offline outbox. 409/400/403 -> roll back + tell the user; 404 -> the booking is gone
 * on the server, so drop the local copy + tell the user; IO/5xx -> retry with backoff.
 */
@HiltWorker
class StatusSyncWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val api: BookingsApi,
    private val bookingDao: BookingDao,
    private val pendingDao: PendingStatusChangeDao,
    private val conflicts: SyncConflicts
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        for (change in pendingDao.all()) {
            try {
                val updated = api.updateStatus(change.bookingId, StatusUpdateRequest(change.targetStatus))
                pendingDao.delete(change.bookingId)
                bookingDao.replaceWithHistory(updated.toEntity(), updated.historyEntities())
            } catch (e: HttpException) {
                if (e.code() == 404) {
                    pendingDao.delete(change.bookingId)
                    bookingDao.delete(change.bookingId)
                    conflicts.emit(SyncConflict(change.bookingId, change.targetStatus, "This booking no longer exists. It was removed."))
                } else if (e.code() == 409 || e.code() == 400 || e.code() == 403) {
                    pendingDao.delete(change.bookingId)
                    bookingDao.updateStatus(change.bookingId, change.previousStatus, pendingSync = false)
                    val reason = when (e.code()) {
                        409 -> "The booking changed on the server."
                        403 -> "Your role is not allowed to make this change."
                        else -> "The server rejected the change."
                    }
                    conflicts.emit(
                        SyncConflict(change.bookingId, change.targetStatus, "$reason Change to ${change.targetStatus} was rolled back.")
                    )
                } else {
                    Timber.w(e, "Status sync failed, will retry")
                    return Result.retry()
                }
            } catch (e: IOException) {
                Timber.w(e, "Status sync offline, will retry")
                return Result.retry()
            }
        }
        return Result.success()
    }

    companion object {
        const val UNIQUE_NAME = "status_sync"
    }
}
