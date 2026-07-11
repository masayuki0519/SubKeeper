package com.subkeeper.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

/**
 * スキーマ変更時は version を上げ、[AppDatabase.Companion] の Migration を追加すること。
 * exportSchema は ksp { arg("room.schemaLocation", ...) } により app/schemas 配下に出力される。
 */
@Database(entities = [SubscriptionEntity::class], version = 1, exportSchema = true)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun subscriptionDao(): SubscriptionDao

    companion object {
        const val DATABASE_NAME = "subkeeper.db"
    }
}
