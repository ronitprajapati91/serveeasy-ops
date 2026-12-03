package com.ronit.serveeasyops.features.catalogue.bridge

import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
data class ServiceSaved(val serviceId: String, val isNew: Boolean)

/** Emitted when Flutter saves a service, so native screens (dashboard) can refresh. */
@Singleton
class CatalogueEvents @Inject constructor() {
    private val _serviceSaved = MutableSharedFlow<ServiceSaved>(
        extraBufferCapacity = 8,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    val serviceSaved: SharedFlow<ServiceSaved> = _serviceSaved.asSharedFlow()

    fun emit(event: ServiceSaved) {
        _serviceSaved.tryEmit(event)
    }
}
