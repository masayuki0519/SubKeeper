package com.subkeeper.app.ui.common

import android.app.Application
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.ActivityInfo
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowToast

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class UrlLauncherTest {

    @Test
    fun `URLを開けるアプリがある場合はACTION_VIEWでそのURLを渡す`() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        val activityInfo = ActivityInfo().apply {
            packageName = "com.example.browser"
            name = "com.example.browser.BrowserActivity"
            exported = true
        }
        val shadowPackageManager = shadowOf(context.packageManager)
        shadowPackageManager.addActivityIfNotPresent(ComponentName(activityInfo.packageName, activityInfo.name))
        shadowPackageManager.addIntentFilterForActivity(
            ComponentName(activityInfo.packageName, activityInfo.name),
            android.content.IntentFilter(Intent.ACTION_VIEW).apply {
                addCategory(Intent.CATEGORY_DEFAULT)
                addCategory(Intent.CATEGORY_BROWSABLE)
                addDataScheme("https")
            },
        )

        openWebsite(context, "https://www.netflix.com")

        val started = shadowOf(context).nextStartedActivity
        assertEquals(Intent.ACTION_VIEW, started?.action)
        assertEquals("https://www.netflix.com", started?.data.toString())
    }

    @Test
    fun `URLを開けるアプリがない場合でも例外を投げずToastで案内する`() {
        val realContext = ApplicationProvider.getApplicationContext<Application>()
        val throwingContext = object : ContextWrapper(realContext) {
            override fun startActivity(intent: Intent) {
                throw ActivityNotFoundException()
            }
        }

        // 例外が外へ伝播しないこと自体がこのテストの主目的。
        openWebsite(throwingContext, "https://www.netflix.com")

        assertEquals("URLを開けるアプリが見つかりませんでした", ShadowToast.getTextOfLatestToast())
    }
}
