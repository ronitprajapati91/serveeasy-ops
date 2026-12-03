package com.ronit.serveeasyops.core.common

import javax.inject.Qualifier
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class IoDispatcher

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class DefaultDispatcher

/** Process-wide scope (SupervisorJob) for work that must outlive a screen, e.g. the WebSocket. */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class ApplicationScope
