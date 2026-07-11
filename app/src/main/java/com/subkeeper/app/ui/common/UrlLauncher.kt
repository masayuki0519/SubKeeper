package com.subkeeper.app.ui.common

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast

/**
 * 標準の [Intent.ACTION_VIEW] で外部ブラウザ／対応アプリにURLを渡す。
 * アプリ内WebViewは使わず、URLを開けるアプリが無い場合もクラッシュさせない。
 * ログイン情報や個人情報などの追加パラメータは一切付与しない。
 */
fun openWebsite(context: Context, url: String) {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
    try {
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, "URLを開けるアプリが見つかりませんでした", Toast.LENGTH_SHORT).show()
    }
}
