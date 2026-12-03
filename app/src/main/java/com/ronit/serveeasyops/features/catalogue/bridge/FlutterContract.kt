package com.ronit.serveeasyops.features.catalogue.bridge

/** Names shared with flutter_catalogue/lib/bridge/native_bridge.dart. Keep both in sync. */
object FlutterContract {
    const val ENGINE_ID = "catalogue_engine"

    const val METHOD_CHANNEL = "com.ronit.serveeasyops/native"
    const val EVENT_CHANNEL = "com.ronit.serveeasyops/native_status"

    // Flutter -> Kotlin
    const val GET_AUTH_TOKEN = "getAuthToken"
    const val GET_BASE_URL = "getBaseUrl"
    const val GET_USER_ROLE = "getUserRole"
    const val ON_SERVICE_SAVED = "onServiceSaved"
    const val ON_UNAUTHORIZED = "onUnauthorized"
}
