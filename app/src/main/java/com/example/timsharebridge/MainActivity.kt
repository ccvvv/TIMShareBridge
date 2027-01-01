package com.example.timsharebridge

import android.app.Activity
import android.content.Intent
import android.content.ComponentName
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {
    private val timPackage = "com.tencent.tim"
    private val qqPackage = "com.tencent.mobileqq"
    private lateinit var report: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(28, 32, 28, 28)
        }
        root.addView(TextView(this).apply {
            text = "TIM Share Bridge · 诊断版"
            textSize = 23f
        })
        root.addView(TextView(this).apply {
            text = "检查已安装客户端、启动入口和系统分享处理能力。不会伪造 QQ 身份。"
            textSize = 14f
            setPadding(0, 12, 0, 16)
        })
        root.addView(Button(this).apply {
            text = "重新检测"
            setOnClickListener { refreshReport() }
        })
        root.addView(Button(this).apply {
            text = "打开 TIM"
            setOnClickListener { launchClient(timPackage) }
        })
        root.addView(Button(this).apply {
            text = "测试文本分享给 TIM"
            setOnClickListener { forwardToTim("来自 TIM Share Bridge 的测试消息") }
        })
        root.addView(Button(this).apply {
            text = "测试 QQ 风格 JumpActivity"
            setOnClickListener {
                launchTimComponent("com.tencent.mobileqq.activity.JumpActivity", "TIMShareBridge 显式组件测试：JumpActivity")
            }
        })
        root.addView(Button(this).apply {
            text = "测试 qfileJumpActivity"
            setOnClickListener {
                launchTimComponent("com.tencent.mobileqq.activity.qfileJumpActivity", "TIMShareBridge 显式组件测试：qfileJumpActivity")
            }
        })
        root.addView(Button(this).apply {
            text = "测试 QfavJumpActivity"
            setOnClickListener {
                launchTimComponent("cooperation.qqfav.widget.QfavJumpActivity", "TIMShareBridge 显式组件测试：QfavJumpActivity")
            }
        })
        root.addView(Button(this).apply {
            text = "测试链接分享给 TIM"
            setOnClickListener { forwardToTim("https://example.com") }
        })
        report = TextView(this).apply {
            textSize = 14f
            setTextIsSelectable(true)
            setPadding(0, 18, 0, 0)
        }
        val scroll = ScrollView(this).apply { addView(report) }
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
        refreshReport()
        handleIncomingShare(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingShare(intent)
    }

    private fun refreshReport() {
        report.text = buildString {
            appendLine("设备 Android API：${Build.VERSION.SDK_INT}")
            appendLine()
            appendLine(clientReport("TIM", timPackage))
            appendLine()
            appendLine(clientReport("手机QQ", qqPackage))
            appendLine()
            appendLine("说明：")
            appendLine("1. 已安装/可启动/能处理 ACTION_SEND 是三项不同检查。")
            appendLine("2. 本报告不能读取游戏内部 SDK 的检测结果。")
            appendLine("3. 若游戏在发出分享 Intent 前就拦截，普通转接 App 收不到请求。")
            appendLine("4. 若游戏发出标准 ACTION_SEND，本工具可作为接收目标并转交 TIM。")
            appendLine("5. 下方三个按钮分别直接启动 TIM 已导出的 QQ 风格组件；启动成功不等于游戏的 QQ 安装检测会通过。")
        }
    }

    private fun clientReport(label: String, pkg: String): String = buildString {
        appendLine("$label（$pkg）")
        try {
            val info = if (Build.VERSION.SDK_INT >= 33) {
                packageManager.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                packageManager.getPackageInfo(pkg, 0)
            }
            appendLine("安装状态：已安装")
            appendLine("版本：${info.versionName ?: "未知"}")
            appendLine("versionCode：${readVersionCode(info)}")
            appendLine("启动入口：${if (packageManager.getLaunchIntentForPackage(pkg) != null) "存在" else "未找到"}")
        } catch (_: Exception) {
            appendLine("安装状态：未检测到（也可能受系统应用可见性限制）")
            appendLine("版本：—")
            appendLine("启动入口：—")
        }
        val handlers = queryShareHandlers(pkg)
        appendLine("文本 ACTION_SEND 处理器：\n${if (handlers.isEmpty()) "未发现" else handlers.joinToString("\n\n")} ")
    }

    @Suppress("DEPRECATION")
    private fun readVersionCode(info: android.content.pm.PackageInfo): Long =
        if (Build.VERSION.SDK_INT >= 28) info.longVersionCode else info.versionCode.toLong()

    private fun queryShareHandlers(pkg: String): List<String> {
        val probe = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            setPackage(pkg)
        }
        return try {
            @Suppress("DEPRECATION")
            packageManager.queryIntentActivities(probe, 0).map { resolveInfo ->
                val activity = resolveInfo.activityInfo
                buildString {
                    append("组件类名：${activity.name}\n")
                    append("实际归属包：${activity.packageName}\n")
                    append("进程：${activity.processName}\n")
                    append("exported：${activity.exported}\n")
                    append("enabled：${activity.enabled}\n")
                    append("权限：${activity.permission ?: "无"}")
                }
            }.distinct()
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun launchClient(pkg: String) {
        val launch = packageManager.getLaunchIntentForPackage(pkg)
        if (launch == null) {
            Toast.makeText(this, "未找到该客户端启动入口", Toast.LENGTH_LONG).show()
        } else {
            startActivity(launch)
        }
    }

    private fun launchTimComponent(className: String, text: String) {
        val explicit = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
            component = ComponentName(timPackage, className)
        }
        try {
            startActivity(explicit)
            Toast.makeText(this, "已向 TIM 请求启动：$className", Toast.LENGTH_LONG).show()
        } catch (e: Exception) {
            val detail = "${e.javaClass.simpleName}: ${e.message ?: "无详细信息"}"
            Toast.makeText(this, "启动失败：$className\\n$detail", Toast.LENGTH_LONG).show()
            report.append("\\n\\n显式组件启动失败：$className\\n$detail")
        }
    }

    private fun forwardToTim(text: String) {
        val probe = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
            setPackage(timPackage)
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
