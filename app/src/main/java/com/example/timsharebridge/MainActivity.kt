package com.example.timsharebridge

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast

class MainActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // The bridge has no user-facing diagnostic screen.
        setContentView(View(this))
        handleIncomingShare(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingShare(intent)
    }

    private fun forwardToTim(text: String) {
        val probe = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
            setPackage("com.tencent.tim")
        }
        @Suppress("DEPRECATION")
        if (packageManager.queryIntentActivities(probe, 0).isEmpty()) {
            Toast.makeText(this, "TIM 未声明可处理文本分享的 Activity", Toast.LENGTH_LONG).show()
            return
        }
        startActivity(Intent.createChooser(probe, "转交给 TIM"))
    }

    private fun handleIncomingShare(incoming: Intent?) {
        if (incoming?.action != Intent.ACTION_SEND) return
        val text = incoming.getCharSequenceExtra(Intent.EXTRA_TEXT)?.toString()
        if (text.isNullOrBlank()) {
            Toast.makeText(this, "收到分享请求，但没有可转交的文本内容", Toast.LENGTH_LONG).show()
        } else {
            forwardToTim(text)
        }
    }
}
