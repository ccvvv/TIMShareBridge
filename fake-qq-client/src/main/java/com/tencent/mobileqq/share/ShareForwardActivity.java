package com.tencent.mobileqq.share;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.Set;

public class ShareForwardActivity extends Activity {
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        forwardShare();
    }

    private void forwardShare() {
        String text = extractText(getIntent());
        if (TextUtils.isEmpty(text)) {
            Toast.makeText(this, "QQ 兼容入口已收到请求，但暂未识别分享字段。请提供分享日志以适配。", Toast.LENGTH_LONG).show();
            setResult(RESULT_CANCELED);
            finish();
            return;
        }

        Intent send = new Intent(Intent.ACTION_SEND);
        send.setType("text/plain");
        send.putExtra(Intent.EXTRA_TEXT, text);
        send.setPackage("com.tencent.tim");
        try {
            startActivity(send);
            setResult(RESULT_OK);
        } catch (Throwable error) {
            Toast.makeText(this, "虚拟环境内未找到可接收分享的 TIM。请先在容器内安装并登录 TIM。", Toast.LENGTH_LONG).show();
            setResult(RESULT_CANCELED);
        }
        finish();
    }

    private String extractText(Intent source) {
        StringBuilder out = new StringBuilder();
        if (source == null) return "";
        CharSequence direct = source.getCharSequenceExtra(Intent.EXTRA_TEXT);
        if (!TextUtils.isEmpty(direct)) out.append(direct);

        Bundle extras = source.getExtras();
        if (extras != null) {
            appendBundle(out, extras, 0);
        }
        Uri data = source.getData();
        if (data != null && !out.toString().contains(data.toString())) {
            appendLine(out, "链接", data.toString());
        }
        return out.toString().trim();
    }

    private void appendBundle(StringBuilder out, Bundle bundle, int depth) {
        if (depth > 2 || bundle == null) return;
        Set<String> keys = bundle.keySet();
        for (String key : keys) {
            Object value;
            try { value = bundle.get(key); } catch (Throwable ignored) { continue; }
            if (value instanceof Bundle) {
                appendBundle(out, (Bundle) value, depth + 1);
            } else if (value instanceof CharSequence || value instanceof String || value instanceof Uri) {
                String s = String.valueOf(value);
                if (!TextUtils.isEmpty(s) && !out.toString().contains(s)) {
                    appendLine(out, key, s);
                }
            } else if (value instanceof ArrayList) {
                for (Object item : (ArrayList<?>) value) {
                    if (item instanceof String && !out.toString().contains((String) item)) {
                        appendLine(out, key, (String) item);
                    }
                }
            }
        }
    }

    private void appendLine(StringBuilder out, String key, String value) {
        if (out.length() > 0) out.append('\n');
        out.append(key).append(": ").append(value);
    }
}
