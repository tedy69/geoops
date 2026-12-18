package com.geoops.app.di

import android.content.Context
import androidx.room.Room
import com.geoops.app.core.database.GeoOpsDatabase
import com.geoops.app.data.local.dao.ActivityDao
import com.geoops.app.data.local.dao.DatasetDao
import com.geoops.app.data.local.dao.PlaceDao
import com.geoops.app.data.local.dao.RelationshipDao
import com.geoops.app.data.local.geo.BundledMapGeoSource
import com.geoops.app.data.local.geo.MapGeoSource
import com.geoops.app.data.location.AndroidLocationGateway
import com.geoops.app.data.local.seed.BundledDatasetSource
import com.geoops.app.data.local.seed.DatasetSource
import com.geoops.app.data.repository.GeoOpsRepositoryImpl
import com.geoops.app.data.theme.SharedPreferencesThemeRepository
import com.geoops.app.domain.location.LocationGateway
import com.geoops.app.domain.repository.GeoOpsRepository
import com.geoops.app.domain.repository.ThemeRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Qualifier
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class IoDispatcher

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class DefaultDispatcher

@Module
@InstallIn(SingletonComponent::class)
object AppModule {
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): GeoOpsDatabase =
        Room.databaseBuilder(context, GeoOpsDatabase::class.java, "geoops.db").build()

    @Provides
    fun provideDatasetDao(database: GeoOpsDatabase): DatasetDao = database.datasetDao()

    @Provides
    fun providePlaceDao(database: GeoOpsDatabase): PlaceDao = database.placeDao()

    @Provides
    fun provideActivityDao(database: GeoOpsDatabase): ActivityDao = database.activityDao()

    @Provides
    fun provideRelationshipDao(database: GeoOpsDatabase): RelationshipDao = database.relationshipDao()

    @Provides
    @IoDispatcher
    fun provideIoDispatcher(): CoroutineDispatcher = Dispatchers.IO

    @Provides
    @DefaultDispatcher
    fun provideDefaultDispatcher(): CoroutineDispatcher = Dispatchers.Default
}

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    @Binds
    @Singleton
    abstract fun bindGeoOpsRepository(implementation: GeoOpsRepositoryImpl): GeoOpsRepository

    @Binds
    @Singleton
    abstract fun bindDatasetSource(implementation: BundledDatasetSource): DatasetSource

    @Binds
    @Singleton
    abstract fun bindMapGeoSource(implementation: BundledMapGeoSource): MapGeoSource

    @Binds
    @Singleton
    abstract fun bindLocationGateway(implementation: AndroidLocationGateway): LocationGateway

    @Binds
    @Singleton
    abstract fun bindThemeRepository(implementation: SharedPreferencesThemeRepository): ThemeRepository
}
