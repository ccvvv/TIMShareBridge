package com.example.timsharebridge

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {
    private val timPackage = "com.tencent.tim"
    private val qqPackage = "com.tencent.mobileqq"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(32, 48, 32, 32)
        }
        val title = TextView(this).apply {
            text = "TIM Share Bridge"
            textSize = 24f
        }
        val status = TextView(this).apply {
            textSize = 16f
            setPadding(0, 24, 0, 24)
            text = "TIM：${installed(timPackage)}\n手机QQ：${installed(qqPackage)}\n\n此工具只能测试向 TIM 发起 Android 分享。"
        }
        val shareText = Button(this).apply {
            text = "测试分享文本到 TIM"
            setOnClickListener { share("来自 TIM Share Bridge 的测试消息") }
        }
        val shareLink = Button(this).apply {
            text = "测试分享链接到 TIM"
            setOnClickListener { share("https://example.com") }
        }
        root.addView(title)
        root.addView(status)
        root.addView(shareText)
        root.addView(shareLink)
        setContentView(root)
    }

    private fun installed(pkg: String): String =
        try { packageManager.getPackageInfo(pkg, 0); "已安装" } catch (_: Exception) { "未安装" }

    private fun share(text: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
            setPackage(timPackage)
        }
        if (intent.resolveActivity(packageManager) != null) {
            startActivity(Intent.createChooser(intent, "分享到 TIM"))
        } else {
            android.widget.Toast.makeText(this, "未找到可处理分享的 TIM Activity", android.widget.Toast.LENGTH_LONG).show()
        }
    }
}
