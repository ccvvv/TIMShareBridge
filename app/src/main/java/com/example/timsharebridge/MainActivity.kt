package com.example.timsharebridge

import android.app.Activity
import android.content.Intent
import android.net.Uri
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

    private fun isLoginLink(text: String): Boolean {
        val urlPattern = Regex("""https?://[^\\s<>"']+""", RegexOption.IGNORE_CASE)
        val loginEndpoint = Regex(
            """(^|[./_-])(login|log-in|signin|sign-in|oauth(?:2(?:\\.0)?)?|authorize|authorization|sso|passport)(?=$|[./?&#=_-])""",
            RegexOption.IGNORE_CASE
        )

        return urlPattern.findAll(text).any { match ->
            val url = match.value.trimEnd('.', ',', ';', ':', '!', '?', ')', ']', '}', '，', '。', '；', '！', '？')
            val uri = Uri.parse(url)
            val endpoint = "${uri.host.orEmpty()}/${uri.path.orEmpty()}"
            loginEndpoint.containsMatchIn(endpoint)
        }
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
        if (text.isNullOrBlank() || isLoginLink(text)) return
        forwardToTim(text)
    }
}
