package com.samiy.financemanager.di

import android.content.Context
import com.samiy.financemanager.BuildConfig
import com.samiy.financemanager.data.local.FinMngrRoomDatabase
import com.samiy.financemanager.data.local.PendingMutationDao
import com.samiy.financemanager.data.local.TransactionDao
import com.samiy.financemanager.data.remote.GasApiService
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideOkHttpClient(): OkHttpClient {
        val noCacheInterceptor = Interceptor { chain ->
            val request = chain.request().newBuilder()
                .header("Cache-Control", "no-cache, no-store, max-age=0, must-revalidate")
                .header("Pragma", "no-cache")
                .header("Expires", "0")
                .build()
            chain.proceed(request)
        }
        return OkHttpClient.Builder()
            .followRedirects(true)
            .followSslRedirects(true)
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(60, TimeUnit.SECONDS)
            .addInterceptor(noCacheInterceptor)
            .build()
    }

    @Provides
    @Singleton
    fun provideGasApiService(client: OkHttpClient): GasApiService {
        val baseUrl = BuildConfig.GAS_URL.let { url ->
            val idx = url.lastIndexOf('/')
            if (idx > 0) url.substring(0, idx + 1) else "$url/"
        }
        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(GasApiService::class.java)
    }

    @Provides
    @Singleton
    fun provideRoomDatabase(@ApplicationContext context: Context): FinMngrRoomDatabase {
        return FinMngrRoomDatabase.getInstance(context)
    }

    @Provides
    fun provideTransactionDao(db: FinMngrRoomDatabase): TransactionDao = db.transactionDao()

    @Provides
    fun providePendingMutationDao(db: FinMngrRoomDatabase): PendingMutationDao = db.pendingMutationDao()
}
