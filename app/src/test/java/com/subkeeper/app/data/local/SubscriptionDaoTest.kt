package com.subkeeper.app.data.local

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.subkeeper.app.data.model.CustomIntervalUnit
import com.subkeeper.app.data.model.RenewalFrequency
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class SubscriptionDaoTest {

    private lateinit var database: AppDatabase
    private lateinit var dao: SubscriptionDao

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            AppDatabase::class.java,
        ).allowMainThreadQueries().build()
        dao = database.subscriptionDao()
    }

    @After
    fun tearDown() {
        database.close()
    }

    private fun entity(
        id: Long = 0,
        name: String = "Netflix",
        date: LocalDate = LocalDate.of(2026, 8, 1),
        frequency: RenewalFrequency = RenewalFrequency.MONTHLY,
    ) = SubscriptionEntity(
        id = id,
        serviceName = name,
        price = 1_000,
        contractStartDate = date.minusMonths(1),
        nextRenewalDate = date,
        frequency = frequency,
        memo = "",
    )

    @Test
    fun `挿入したデータを取得できる`() = runTest {
        val id = dao.insert(entity(name = "Netflix"))
        val loaded = dao.getById(id)
        assertEquals("Netflix", loaded?.serviceName)
    }

    @Test
    fun `observeAllは次回更新日の昇順で返す`() = runTest {
        dao.insert(entity(name = "C", date = LocalDate.of(2026, 10, 1)))
        dao.insert(entity(name = "A", date = LocalDate.of(2026, 8, 1)))
        dao.insert(entity(name = "B", date = LocalDate.of(2026, 9, 1)))

        val result = dao.observeAll().first()
        assertEquals(listOf("A", "B", "C"), result.map { it.serviceName })
    }

    @Test
    fun `更新すると内容が反映される`() = runTest {
        val id = dao.insert(entity(name = "Netflix"))
        val loaded = dao.getById(id)!!
        dao.update(loaded.copy(price = 1_980))

        assertEquals(1_980L, dao.getById(id)?.price)
    }

    @Test
    fun `削除するとデータが取得できなくなる`() = runTest {
        val id = dao.insert(entity(name = "Netflix"))
        dao.deleteById(id)

        assertNull(dao.getById(id))
    }

    @Test
    fun `カスタム周期の値と単位を保存し取得できる`() = runTest {
        val id = dao.insert(
            entity(name = "カスタムサービス", frequency = RenewalFrequency.CUSTOM).copy(
                customIntervalValue = 14,
                customIntervalUnit = CustomIntervalUnit.DAY,
            ),
        )

        val loaded = dao.getById(id)
        assertEquals(RenewalFrequency.CUSTOM, loaded?.frequency)
        assertEquals(14, loaded?.customIntervalValue)
        assertEquals(CustomIntervalUnit.DAY, loaded?.customIntervalUnit)
    }

    @Test
    fun `カスタム周期でない場合はcustomIntervalの列はnullのまま保存される`() = runTest {
        val id = dao.insert(entity(frequency = RenewalFrequency.MONTHLY))

        val loaded = dao.getById(id)
        assertNull(loaded?.customIntervalValue)
        assertNull(loaded?.customIntervalUnit)
    }
}
