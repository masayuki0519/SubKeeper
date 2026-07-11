package com.subkeeper.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * スキーマ変更時は version を上げ、[AppDatabase.Companion] の Migration を追加すること。
 * exportSchema は ksp { arg("room.schemaLocation", ...) } により app/schemas 配下に出力される。
 */
@Database(entities = [SubscriptionEntity::class], version = 2, exportSchema = true)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun subscriptionDao(): SubscriptionDao

    companion object {
        const val DATABASE_NAME = "subkeeper.db"

        /**
         * v1 -> v2: プリセットサービスカタログ対応のため serviceId / websiteUrl / category を追加。
         * 既存行の category は SubscriptionCategory.OTHER 相当（'OTHER'）で初期化し、
         * 既存データを壊さない。
         */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE subscriptions ADD COLUMN serviceId TEXT")
                db.execSQL("ALTER TABLE subscriptions ADD COLUMN websiteUrl TEXT")
                db.execSQL(
                    "ALTER TABLE subscriptions ADD COLUMN category TEXT NOT NULL DEFAULT 'OTHER'",
                )
            }
        }
    }
}
