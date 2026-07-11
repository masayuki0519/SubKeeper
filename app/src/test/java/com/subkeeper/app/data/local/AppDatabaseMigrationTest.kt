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
}
