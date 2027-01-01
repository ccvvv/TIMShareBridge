package com.tencent.open.agent

import android.app.Activity
import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.widget.Toast

/**
 * Experimental relay for the QQ OpenSDK SSO entry point.
 *
 * The game/QQ OpenSDK explicitly targets
 * com.tencent.mobileqq/com.tencent.open.agent.AgentActivity.
 * This bridge receives that exact component call and forwards the untouched
 * action/data/type/categories/extras to TIM's corresponding exported entry.
 */
class AgentActivity : Activity() {

    companion object {
        private const val TAG = "TIMLoginRelay"
        private const val REQUEST_TIM_LOGIN = 7301
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val target = Intent(intent).apply {
            component = ComponentName(
                "com.tencent.tim",
                "com.tencent.open.agent.AgentActivity"
            )
            // Do not carry task-management flags from the caller into TIM.
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }

        try {
            startActivityForResult(target, REQUEST_TIM_LOGIN)
        } catch (error: Exception) {
            Log.e(TAG, "TIM SSO AgentActivity could not be launched", error)
            Toast.makeText(this, "TIM 登录组件无法接收此授权请求", Toast.LENGTH_LONG).show()
            setResult(RESULT_CANCELED)
            finish()
        }
    }

    @Deprecated("Deprecated in Android, retained for the legacy SDK result contract")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != REQUEST_TIM_LOGIN) return

        // Return TIM's original result Intent to the game without synthesizing
        // access tokens, OpenID values, or any authorization response.
        setResult(resultCode, data)
        finish()
    }
}
