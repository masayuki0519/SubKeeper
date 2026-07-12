package com.subkeeper.app.catalog

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.test.core.app.ApplicationProvider
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class FavoriteServiceRepositoryTest {

    private fun newDataStore(fileName: String = "test_favorites_${UUID.randomUUID()}"): DataStore<Preferences> {
        val context = ApplicationProvider.getApplicationContext<Context>()
        return PreferenceDataStoreFactory.create(
            produceFile = { context.preferencesDataStoreFile(fileName) },
        )
    }

    @Test
    fun `お気に入りに追加すると反映される`() = runTest {
        val repository = FavoriteServiceRepository(newDataStore())

        repository.toggleFavorite("netflix")

        assertEquals(setOf("netflix"), repository.favoriteIds.first())
    }

    @Test
    fun `同じIDをもう一度切り替えるとお気に入りから外れる`() = runTest {
        val repository = FavoriteServiceRepository(newDataStore())

        repository.toggleFavorite("netflix")
        repository.toggleFavorite("netflix")

        assertTrue(repository.favoriteIds.first().isEmpty())
    }

    @Test
    fun `複数のserviceIdを個別に管理できる`() = runTest {
        val repository = FavoriteServiceRepository(newDataStore())

        repository.toggleFavorite("netflix")
        repository.toggleFavorite("spotify")
        assertEquals(setOf("netflix", "spotify"), repository.favoriteIds.first())

        repository.toggleFavorite("netflix")
        assertEquals(setOf("spotify"), repository.favoriteIds.first())
    }

    @Test
    fun `お気に入りの変更はディスク上のファイルへ書き込まれる（アプリ再起動後も保持される根拠）`() = runTest {
        // DataStoreは同一ファイルに対する複数インスタンスの同時オープンを許さないため、
        // 「プロセスを再起動して新しいインスタンスから読み直す」ことをそのまま単一JVM内の
        // テストで再現するのは難しい。その代わり、書き込みが実際にディスク上の永続ファイルへ
        // コミットされていることを直接確認することで、アプリ再起動後も保持される根拠とする。
        val context = ApplicationProvider.getApplicationContext<Context>()
        val fileName = "test_favorites_${UUID.randomUUID()}"
        val repository = FavoriteServiceRepository(newDataStore(fileName))

        repository.toggleFavorite("spotify")

        val file = context.preferencesDataStoreFile(fileName)
        assertTrue(file.exists())
        assertTrue(file.length() > 0)
    }
}
