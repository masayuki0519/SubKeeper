package com.subkeeper.app.ui.ads

import android.view.ViewGroup
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.LoadAdError
import com.subkeeper.app.BuildConfig

/**
 * ホーム画面最下部に固定表示するアンカー型アダプティブバナー広告。
 *
 * - 登録・編集・サービス選択画面には呼び出し自体を置かないことで表示しないようにしている
 * - 読み込みに失敗した場合は高さを持つコンテナごと表示しない（大きな空白を残さない）
 * - AdViewは [AndroidView] の `onRelease` でComposeのライフサイクルに合わせて破棄し、
 *   画面回転や画面離脱時のメモリリークを防ぐ
 * - [BuildConfig.ADS_ENABLED] がfalseの場合（Releaseで本番IDが未設定の場合）は
 *   ネットワークリクエスト自体を発生させず、何も描画しない
 */
@Composable
fun HomeBannerAd(modifier: Modifier = Modifier) {
    if (!BuildConfig.ADS_ENABLED) return

    var isFailed by remember { mutableStateOf(false) }
    if (isFailed) return

    val context = LocalContext.current
    val density = LocalDensity.current
    val screenWidthDp = with(density) { context.resources.displayMetrics.widthPixels / density.density }.toInt()

    Surface(
        modifier = modifier.fillMaxWidth(),
        tonalElevation = 2.dp,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        AndroidView(
            modifier = Modifier
                .fillMaxWidth()
                .wrapContentHeight()
                .padding(vertical = 4.dp),
            factory = { viewContext ->
                AdView(viewContext).apply {
                    setAdSize(AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(viewContext, screenWidthDp))
                    adUnitId = BuildConfig.ADMOB_BANNER_UNIT_ID
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                    )
                    adListener = object : AdListener() {
                        override fun onAdFailedToLoad(error: LoadAdError) {
                            isFailed = true
                        }
                    }
                    loadAd(AdRequest.Builder().build())
                }
            },
            onRelease = { adView -> adView.destroy() },
        )
    }
}
