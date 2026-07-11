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
@Database(entities = [SubscriptionEntity::class], version = 3, exportSchema = true)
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

        /**
         * v2 -> v3: 「次回更新日」の直接入力から「契約開始日 + 更新頻度」による自動計算へ変更し、
         * 通知タイミングも固定4種類から選択式（[com.subkeeper.app.data.model.ReminderOffset]）に変更した。
         *
         * 既存の `nextRenewalDate` は更新サイクル上のどこかの1点を指す値であり、
         * ユーザーが実際に契約を開始した日付ではないため、これを新しい `contractStartDate` へ
         * 単純にコピーすると誤った日付をユーザーに表示することになる。本アプリはまだ実運用前
         * （Phase 3, 未リリース）であり、既存登録データは開発・検証用のテストデータのみのため、
         * ユーザーの確認のうえ、subscriptions テーブルを再作成し既存データは破棄する方針とした。
         * （詳細は docs/DECISIONS.md）
         */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("DROP TABLE IF EXISTS subscriptions")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `subscriptions` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`serviceName` TEXT NOT NULL, " +
                        "`price` INTEGER NOT NULL, " +
                        "`contractStartDate` INTEGER NOT NULL, " +
                        "`nextRenewalDate` INTEGER NOT NULL, " +
                        "`frequency` TEXT NOT NULL, " +
                        "`memo` TEXT NOT NULL, " +
                        "`serviceId` TEXT, " +
                        "`websiteUrl` TEXT, " +
                        "`category` TEXT NOT NULL, " +
                        "`reminderOffsets` TEXT NOT NULL)",
                )
            }
        }
    }
}
