package com.samiy.financemanager.di

import android.content.Context
import com.samiy.financemanager.data.FinanceRepository
import com.samiy.financemanager.data.local.FinMngrRoomDatabase
import com.samiy.financemanager.data.local.PendingMutationDao
import com.samiy.financemanager.data.local.TransactionDao
import com.samiy.financemanager.data.remote.OkHttpGasClient
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideGasClient(): OkHttpGasClient = OkHttpGasClient

    @Provides
    @Singleton
    fun provideFinanceRepository(@ApplicationContext context: Context): FinanceRepository =
        FinanceRepository.getInstance(context)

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
