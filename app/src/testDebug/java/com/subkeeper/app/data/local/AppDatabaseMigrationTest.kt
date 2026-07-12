package com.subkeeper.app.data.local

import androidx.room.testing.MigrationTestHelper
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class AppDatabaseMigrationTest {

    private val databaseName = "migration-test.db"

    @get:Rule
    val helper: MigrationTestHelper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        AppDatabase::class.java,
    )

    @Test
    fun `v1からv2へのMigrationで既存データが保持され新しい列にデフォルト値が入る`() {
        helper.createDatabase(databaseName, 1).apply {
            execSQL(
                """
                INSERT INTO subscriptions (id, serviceName, price, nextRenewalDate, frequency, memo)
                VALUES (1, 'Netflix', 1500, 19000, 'MONTHLY', 'メモ')
                """.trimIndent(),
            )
            close()
        }

        val migratedDb = helper.runMigrationsAndValidate(databaseName, 2, true, AppDatabase.MIGRATION_1_2)

        val cursor = migratedDb.query("SELECT * FROM subscriptions WHERE id = 1")
        cursor.use {
            assertTrue(it.moveToFirst())
            assertEquals("Netflix", it.getString(it.getColumnIndexOrThrow("serviceName")))
            assertEquals(1500L, it.getLong(it.getColumnIndexOrThrow("price")))
            assertEquals(19000L, it.getLong(it.getColumnIndexOrThrow("nextRenewalDate")))
            assertEquals("MONTHLY", it.getString(it.getColumnIndexOrThrow("frequency")))
            assertEquals("メモ", it.getString(it.getColumnIndexOrThrow("memo")))
            assertEquals("OTHER", it.getString(it.getColumnIndexOrThrow("category")))
            assertTrue(it.isNull(it.getColumnIndexOrThrow("serviceId")))
            assertTrue(it.isNull(it.getColumnIndexOrThrow("websiteUrl")))
        }
    }

    @Test
    fun `v2からv3へのMigrationはテーブルを再作成しCLOUDカテゴリを含む既存データを破棄する`() {
        helper.createDatabase(databaseName, 2).apply {
            execSQL(
                """
                INSERT INTO subscriptions (id, serviceName, price, nextRenewalDate, frequency, memo, serviceId, websiteUrl, category)
                VALUES (1, 'iCloud+', 200, 19000, 'MONTHLY', '', NULL, NULL, 'CLOUD')
                """.trimIndent(),
            )
            close()
        }

        val migratedDb = helper.runMigrationsAndValidate(databaseName, 3, true, AppDatabase.MIGRATION_2_3)

        // v2時点のデータ（CLOUDカテゴリを含む）はcontractStartDateを補完できないため、
        // テーブルごと再作成して破棄する（詳細はdocs/DECISIONS.md）。
        val countCursor = migratedDb.query("SELECT COUNT(*) FROM subscriptions")
        countCursor.use {
            it.moveToFirst()
            assertEquals(0, it.getInt(0))
        }

        // 新スキーマの列が正しく作成されていること（挿入して確認）
        migratedDb.execSQL(
            """
            INSERT INTO subscriptions
                (id, serviceName, price, contractStartDate, nextRenewalDate, frequency, memo, category, reminderOffsets)
            VALUES (1, 'Netflix', 1500, 19000, 19031, 'MONTHLY', '', 'OTHER', 'ONE_DAY_BEFORE')
            """.trimIndent(),
        )
        val cursor = migratedDb.query("SELECT * FROM subscriptions WHERE id = 1")
        cursor.use {
            assertTrue(it.moveToFirst())
            assertEquals("OTHER", it.getString(it.getColumnIndexOrThrow("category")))
        }
    }

    @Test
    fun `v3からv4へのMigrationは既存データを保持したままカスタム周期用の列を追加する`() {
        helper.createDatabase(databaseName, 3).apply {
            execSQL(
                """
                INSERT INTO subscriptions
                    (id, serviceName, price, contractStartDate, nextRenewalDate, frequency, memo, category, reminderOffsets)
                VALUES (1, 'Netflix', 1500, 19000, 19031, 'MONTHLY', 'メモ', 'OTHER', 'ONE_DAY_BEFORE')
                """.trimIndent(),
            )
            close()
        }

        val migratedDb = helper.runMigrationsAndValidate(databaseName, 4, true, AppDatabase.MIGRATION_3_4)

        // 既存データが破棄されずそのまま残っており、新規列はNULLで初期化されている。
        val cursor = migratedDb.query("SELECT * FROM subscriptions WHERE id = 1")
        cursor.use {
            assertTrue(it.moveToFirst())
            assertEquals("Netflix", it.getString(it.getColumnIndexOrThrow("serviceName")))
            assertEquals(1500L, it.getLong(it.getColumnIndexOrThrow("price")))
            assertEquals("MONTHLY", it.getString(it.getColumnIndexOrThrow("frequency")))
            assertEquals("メモ", it.getString(it.getColumnIndexOrThrow("memo")))
            assertTrue(it.isNull(it.getColumnIndexOrThrow("customIntervalValue")))
            assertTrue(it.isNull(it.getColumnIndexOrThrow("customIntervalUnit")))
        }

        // 新しい列にカスタム周期の値を書き込めることも確認する。
        migratedDb.execSQL(
            """
            INSERT INTO subscriptions
                (id, serviceName, price, contractStartDate, nextRenewalDate, frequency,
                 customIntervalValue, customIntervalUnit, memo, category, reminderOffsets)
            VALUES (2, 'カスタムサービス', 1000, 19000, 19014, 'CUSTOM', 14, 'DAY', '', 'OTHER', 'ONE_DAY_BEFORE')
            """.trimIndent(),
        )
        val customCursor = migratedDb.query("SELECT * FROM subscriptions WHERE id = 2")
        customCursor.use {
            assertTrue(it.moveToFirst())
            assertEquals(14, it.getInt(it.getColumnIndexOrThrow("customIntervalValue")))
            assertEquals("DAY", it.getString(it.getColumnIndexOrThrow("customIntervalUnit")))
        }
    }
}
