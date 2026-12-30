package com.example.mediqo.di

import android.content.Context
import androidx.room.Room
import com.example.mediqo.BuildConfig
import com.example.mediqo.data.local.MediQODatabase
import com.example.mediqo.data.remote.AuthInterceptor
import com.example.mediqo.data.remote.MediQOApiService
import com.example.mediqo.data.repository.AnalyticsRepositoryImpl
import com.example.mediqo.data.repository.AuthRepositoryImpl
import com.example.mediqo.data.repository.BillingRepositoryImpl
import com.example.mediqo.data.repository.DashboardRepositoryImpl
import com.example.mediqo.data.repository.ExpiryRepositoryImpl
import com.example.mediqo.data.repository.InventoryRepositoryImpl
import com.example.mediqo.data.repository.LowStockRepositoryImpl
import com.example.mediqo.data.repository.PrescriptionRepositoryImpl
import com.example.mediqo.data.repository.PurchaseRepositoryImpl
import com.example.mediqo.data.repository.SettingsRepositoryImpl
import com.example.mediqo.data.repository.SupplierRepositoryImpl
import com.example.mediqo.domain.repository.AnalyticsRepository
import com.example.mediqo.domain.repository.AuthRepository
import com.example.mediqo.domain.repository.BillingRepository
import com.example.mediqo.domain.repository.DashboardRepository
import com.example.mediqo.domain.repository.ExpiryRepository
import com.example.mediqo.domain.repository.InventoryRepository
import com.example.mediqo.domain.repository.LowStockRepository
import com.example.mediqo.domain.repository.PrescriptionRepository
import com.example.mediqo.domain.repository.PurchaseRepository
import com.example.mediqo.domain.repository.SettingsRepository
import com.example.mediqo.domain.repository.SupplierRepository
import com.google.gson.Gson
import com.google.gson.GsonBuilder
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {
    @Provides
    @Singleton
    fun provideGson(): Gson = GsonBuilder().create()
}

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): MediQODatabase {
        return Room.databaseBuilder(
            context,
            MediQODatabase::class.java,
            "mediqo_local.db"
        ).fallbackToDestructiveMigration(dropAllTables = true).build()
    }
}

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {
    @Provides
    @Singleton
    fun provideOkHttpClient(authInterceptor: AuthInterceptor): OkHttpClient {
        val logging = HttpLoggingInterceptor().apply {
            // Never log headers/body to avoid leaking JWT tokens or passwords.
            level = if (BuildConfig.DEBUG) HttpLoggingInterceptor.Level.BASIC else HttpLoggingInterceptor.Level.NONE
        }
        return OkHttpClient.Builder()
            .addInterceptor(authInterceptor)
            .addInterceptor(logging)
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .build()
    }

    @Provides
    @Singleton
    fun provideRetrofit(okHttpClient: OkHttpClient, gson: Gson): Retrofit {
        return Retrofit.Builder()
            .baseUrl(BuildConfig.DEFAULT_API_BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create(gson))
            .build()
    }

    @Provides
    @Singleton
    fun provideMediQOApiService(retrofit: Retrofit): MediQOApiService =
        retrofit.create(MediQOApiService::class.java)
}

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    @Binds @Singleton abstract fun bindAuthRepository(impl: AuthRepositoryImpl): AuthRepository
    @Binds @Singleton abstract fun bindDashboardRepository(impl: DashboardRepositoryImpl): DashboardRepository
    @Binds @Singleton abstract fun bindPrescriptionRepository(impl: PrescriptionRepositoryImpl): PrescriptionRepository
    @Binds @Singleton abstract fun bindInventoryRepository(impl: InventoryRepositoryImpl): InventoryRepository
    @Binds @Singleton abstract fun bindExpiryRepository(impl: ExpiryRepositoryImpl): ExpiryRepository
    @Binds @Singleton abstract fun bindLowStockRepository(impl: LowStockRepositoryImpl): LowStockRepository
    @Binds @Singleton abstract fun bindSupplierRepository(impl: SupplierRepositoryImpl): SupplierRepository
    @Binds @Singleton abstract fun bindPurchaseRepository(impl: PurchaseRepositoryImpl): PurchaseRepository
    @Binds @Singleton abstract fun bindBillingRepository(impl: BillingRepositoryImpl): BillingRepository
    @Binds @Singleton abstract fun bindAnalyticsRepository(impl: AnalyticsRepositoryImpl): AnalyticsRepository
    @Binds @Singleton abstract fun bindSettingsRepository(impl: SettingsRepositoryImpl): SettingsRepository
}
