package com.ronit.serveeasyops.features.catalogue.bridge

import android.content.Context
import io.flutter.embedding.android.FlutterActivity
object CatalogueLauncher {
    fun open(context: Context) {
        context.startActivity(
            FlutterActivity.withCachedEngine(FlutterContract.ENGINE_ID).build(context)
        )
    }
}
