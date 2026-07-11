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
 *
 * [Context.startActivity] は Activity ではない Context（Application Context 等）から
 * 呼ばれると `FLAG_ACTIVITY_NEW_TASK` が無いことを理由に例外を投げる。呼び出し元が
 * 常に Activity の Context とは限らないため、防御的に付与しておく。
 */
fun openWebsite(context: Context, url: String) {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    try {
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, "URLを開けるアプリが見つかりませんでした", Toast.LENGTH_SHORT).show()
    }
}
