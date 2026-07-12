package com.subkeeper.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Debugビルドの広告設定が常にGoogle公式のテストIDのままであることを保証する回帰テスト。
 * `testDebugUnitTest` はDebugバリアントのBuildConfigに対して実行されるため、
 * ここで本番広告IDを誤って直書きしてしまう変更を検出できる。
 */
class BuildConfigAdsTest {

    @Test
    fun `Debugビルドでは広告が有効になっている`() {
        assertTrue(BuildConfig.ADS_ENABLED)
    }

    @Test
    fun `DebugビルドのバナーIDはGoogle公式のテストIDである`() {
        assertEquals("ca-app-pub-3940256099942544/9214589741", BuildConfig.ADMOB_BANNER_UNIT_ID)
    }
}
