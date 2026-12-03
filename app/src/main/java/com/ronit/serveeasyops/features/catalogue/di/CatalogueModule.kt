package com.ronit.serveeasyops.features.catalogue.di

import com.ronit.serveeasyops.features.catalogue.data.remote.CatalogueApi
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import retrofit2.Retrofit
@Module
@InstallIn(SingletonComponent::class)
object CatalogueModule {
    @Provides
    @Singleton
    fun provideCatalogueApi(retrofit: Retrofit): CatalogueApi = retrofit.create(CatalogueApi::class.java)
}
