package com.example.timsharebridge

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.Toast

/**
 * Normal-profile experiment: receive only standard Android share intents and
 * relay their payload to the installed TIM app. This cannot satisfy a caller
 * that first hard-checks the com.tencent.mobileqq package or starts QQ
 * components explicitly; it is intended to determine whether the game emits
 * a generic ACTION_SEND/ACTION_SEND_MULTIPLE intent at all.
 */
class MainActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(View(this))
        handleIncomingShare(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingShare(intent)
    }

    private fun handleIncomingShare(incoming: Intent?) {
        if (incoming == null) return
        if (incoming.action != Intent.ACTION_SEND &&
            incoming.action != Intent.ACTION_SEND_MULTIPLE
        ) return

        val mime = incoming.type ?: "*/*"
        val forwarded = Intent(incoming).apply {
            component = null
            selector = null
            setPackage("com.tencent.tim")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        val handlers = packageManager.queryIntentActivities(forwarded, 0)
        if (handlers.isEmpty()) {
            Toast.makeText(
                this,
                "已收到游戏分享（$mime），但 TIM 没有匹配的接收组件",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        try {
            startActivity(Intent.createChooser(forwarded, "转交给 TIM"))
            Toast.makeText(
                this,
                "已收到游戏分享：${incoming.action} / $mime",
                Toast.LENGTH_LONG
            ).show()
        } catch (e: Exception) {
            Toast.makeText(
                this,
                "转交 TIM 失败：${e.javaClass.simpleName}",
                Toast.LENGTH_LONG
            ).show()
        }
    }
}
