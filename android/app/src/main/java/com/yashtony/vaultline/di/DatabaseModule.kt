package com.yashtony.vaultline.di

import android.content.Context
import androidx.room.Room
import com.yashtony.vaultline.data.local.AppDatabase
import com.yashtony.vaultline.data.local.TransactionDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun appDatabase(@ApplicationContext ctx: Context): AppDatabase =
        Room.databaseBuilder(ctx, AppDatabase::class.java, "vaultline.db")
            .fallbackToDestructiveMigration()
            .build()

    @Provides
    fun transactionDao(db: AppDatabase): TransactionDao = db.transactionDao()
}
