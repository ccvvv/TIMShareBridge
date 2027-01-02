package com.tencent.open.agent

import android.app.Activity
import android.content.ComponentName
import android.content.Intent
import android.content.ActivityNotFoundException
import android.os.Bundle
import android.util.Log

/**
 * Transparent request/result relay for the QQ OpenSDK AgentActivity entry point.
 *
 * The bridge does not inspect, persist, or modify OAuth credentials. It forwards
 * the original request to TIM and returns TIM's Activity result unchanged.
 * TIM may reject the request if it enforces caller signature/package validation.
 */
class AgentActivity : Activity() {

    companion object {
        private const val TAG = "TIMLoginRelay"
        private const val REQUEST_TIM = 0x5449
        private const val TIM_PACKAGE = "com.tencent.tim"
        private const val AGENT_CLASS = "com.tencent.open.agent.AgentActivity"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val source = intent
        if (source == null) {
            fail("Missing incoming login request")
            return
        }

        val actionName = source.getStringExtra("key_action").orEmpty()
        if (actionName != "action_login") {
            Log.w(TAG, "Received AgentActivity request with unsupported key_action")
            fail("Unsupported QQ OpenSDK action")
            return
        }

        val target = Intent(source).apply {
            component = ComponentName(TIM_PACKAGE, AGENT_CLASS)
            setPackage(TIM_PACKAGE)
            // The caller started this proxy for a result; keep the result chain
            // inside this Activity rather than forwarding the original caller.
            addFlags(Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS)
        }

        try {
            startActivityForResult(target, REQUEST_TIM)
        } catch (e: ActivityNotFoundException) {
            Log.e(TAG, "TIM does not expose the expected AgentActivity", e)
            fail("TIM login entry is unavailable")
        } catch (e: SecurityException) {
            Log.e(TAG, "TIM rejected the login relay launch", e)
            fail("TIM rejected the login relay")
        } catch (e: Exception) {
            Log.e(TAG, "Unable to forward login request to TIM", e)
            fail("Unable to forward login request")
        }
    }

    @Deprecated("Activity result API retained for transparent legacy OpenSDK callback")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != REQUEST_TIM) return
        // Return the exact result payload to the original game caller.
        setResult(resultCode, data)
        finish()
    }

    private fun fail(reason: String) {
        setResult(RESULT_CANCELED, Intent().putExtra("tim_bridge_error", reason))
        finish()
    }
}
