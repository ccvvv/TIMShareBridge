package com.example.timsharebridge

import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast

class MainActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (packageName != "com.tencent.mobileqq") {
            showTimDiagnostics()
            return
        }
        setContentView(View(this))
        handleIncomingShare(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingShare(intent)
    }

    private fun showTimDiagnostics() {
        val report = buildTimReport()
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 24, 24, 24)
        }
        val title = TextView(this).apply {
            text = "TIM 官方登录入口诊断"
            textSize = 21f
        }
        val description = TextView(this).apply {
            text = "只读取 TIM 对外公开的组件信息并探测常见 Intent 解析结果；不会启动登录、发送授权请求或读取账号数据。"
            textSize = 14f
            setPadding(0, 12, 0, 16)
        }
        val output = TextView(this).apply {
            text = report
            textSize = 13f
            setTextIsSelectable(true)
        }
        val copy = Button(this).apply {
            text = "复制诊断结果"
            setOnClickListener {
                val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                clipboard.setPrimaryClip(ClipData.newPlainText("TIM diagnostics", report))
                Toast.makeText(this@MainActivity, "诊断结果已复制", Toast.LENGTH_SHORT).show()
            }
        }
        root.addView(title)
        root.addView(description)
        root.addView(copy)
        val scroll = ScrollView(this).apply { addView(output) }
        root.addView(scroll, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
        ))
        setContentView(root)
    }

    @Suppress("DEPRECATION")
    private fun buildTimReport(): String {
        val pm = packageManager
        val pkg = "com.tencent.tim"
        val out = StringBuilder()
        out.appendLine("TIM package: $pkg")
        out.appendLine("Android API: ${Build.VERSION.SDK_INT}")
        try {
            val info = if (Build.VERSION.SDK_INT >= 33) {
                pm.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(PackageManager.GET_ACTIVITIES.toLong()))
            } else {
                pm.getPackageInfo(pkg, PackageManager.GET_ACTIVITIES)
            }
            out.appendLine("Version: ${info.versionName ?: "unknown"}")
            out.appendLine("VersionCode: ${if (Build.VERSION.SDK_INT >= 28) info.longVersionCode else info.versionCode}")
            out.appendLine()
            out.appendLine("Exported activities:")
            val activities = info.activities.orEmpty()
                .filter { it.exported && it.enabled }
                .sortedBy { it.name }
            if (activities.isEmpty()) out.appendLine("  (none visible/exported)")
            activities.forEach { activity ->
                out.appendLine("  ${activity.name}")
                out.appendLine("    permission: ${activity.permission ?: "(none)"}")
                out.appendLine("    enabled: ${activity.enabled}")
            }
        } catch (e: Exception) {
            out.appendLine("PACKAGE_LOOKUP_ERROR: ${e.javaClass.simpleName}: ${e.message}")
        }

        out.appendLine()
        out.appendLine("Intent resolution probes (TIM package-scoped):")
        val probes = mutableListOf<Intent>()
        probes += Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        probes += Intent(Intent.ACTION_SEND).setType("text/plain")
        probes += Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:10000"))
        probes += Intent("com.tencent.mobileqq.action.LOGIN")
        probes += Intent("com.tencent.tim.action.LOGIN")
        listOf("mqqapi", "mqqopensdkapi", "tim", "tencent").forEach { scheme ->
            probes += Intent(Intent.ACTION_VIEW, Uri.parse("$scheme://diagnostic"))
        }
        probes.forEach { probe ->
            probe.setPackage(pkg)
            val resolved = try {
                pm.queryIntentActivities(probe, PackageManager.MATCH_DEFAULT_ONLY)
                    .map { it.activityInfo?.name ?: "unknown" }
            } catch (e: Exception) {
                listOf("ERROR:${e.javaClass.simpleName}")
            }
            val descriptor = "${probe.action} ${probe.data?.scheme ?: ""} ${probe.type ?: ""}".trim()
            out.appendLine("  $descriptor -> ${if (resolved.isEmpty()) "no match" else resolved.joinToString()}")
        }
        out.appendLine()
        out.appendLine("Notes:")
        out.appendLine("- Android only exposes public/exported component metadata to this diagnostic app.")
        out.appendLine("- A no-match result does not prove that TIM has no private SDK entry point.")
        out.appendLine("- This report does not prove that a third-party OAuth request will be accepted.")
        out.appendLine("- No login, account, password, token, or callback data is collected.")
        return out.toString()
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
