package com.ccvvv.timsharecompat;

import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.util.Log;

import java.util.Collections;
import java.util.List;

import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

public final class SharePackageIsolationHook implements IXposedHookLoadPackage {
    private static final String TAG = "TIMShareCompat";
    private static final String QQ = "com.tencent.mobileqq";

    @Override
    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam lpparam) {
        // Scope this module to the game in the container's module manager.
        // Do not hook TIM or the fake QQ client itself.
        if (QQ.equals(lpparam.packageName) || "com.tencent.tim".equals(lpparam.packageName)) {
            return;
        }

        try {
            Class<?> pm = XposedHelpers.findClass("android.app.ApplicationPackageManager", null);
            hookPackageInfo(pm);
            hookApplicationInfo(pm);
            hookLaunchIntent(pm);
            hookIntentQueries(pm);
            XposedBridge.log(TAG + ": hooks installed in " + lpparam.packageName);
        } catch (Throwable t) {
            XposedBridge.log(TAG + ": hook installation failed: " + Log.getStackTraceString(t));
        }
    }

    private static void hookPackageInfo(Class<?> pm) {
        XposedBridge.hookAllMethods(pm, "getPackageInfo", new XC_MethodHook() {
            @Override protected void beforeHookedMethod(MethodHookParam param) {
                if (isQQArgument(param.args) && isLoginProbe()) {
                    logDecision("getPackageInfo", "HIDE", param.args);
                    param.setThrowable(new PackageManager.NameNotFoundException(QQ));
                } else if (isQQArgument(param.args)) {
                    logDecision("getPackageInfo", "VISIBLE", param.args);
                }
            }
        });
    }

    private static void hookApplicationInfo(Class<?> pm) {
        XposedBridge.hookAllMethods(pm, "getApplicationInfo", new XC_MethodHook() {
            @Override protected void beforeHookedMethod(MethodHookParam param) {
                if (isQQArgument(param.args) && isLoginProbe()) {
                    logDecision("getApplicationInfo", "HIDE", param.args);
                    param.setThrowable(new PackageManager.NameNotFoundException(QQ));
                } else if (isQQArgument(param.args)) {
                    logDecision("getApplicationInfo", "VISIBLE", param.args);
                }
            }
        });
    }

    private static void hookLaunchIntent(Class<?> pm) {
        XposedBridge.hookAllMethods(pm, "getLaunchIntentForPackage", new XC_MethodHook() {
            @Override protected void beforeHookedMethod(MethodHookParam param) {
                if (isQQArgument(param.args) && isLoginProbe()) {
                    logDecision("getLaunchIntentForPackage", "HIDE", param.args);
                    param.setResult(null);
                } else if (isQQArgument(param.args)) {
                    logDecision("getLaunchIntentForPackage", "VISIBLE", param.args);
                }
            }
        });
    }

    private static void hookIntentQueries(Class<?> pm) {
        XC_MethodHook callback = new XC_MethodHook() {
            @Override protected void beforeHookedMethod(MethodHookParam param) {
                if (param.args.length == 0 || !(param.args[0] instanceof Intent)) return;
                Intent intent = (Intent) param.args[0];
                if (!targetsQQ(intent)) return;
                if (isLoginProbe()) {
                    logDecision(param.method.getName(), "HIDE", new Object[]{intent});
                    if ("resolveActivity".equals(param.method.getName())) {
                        param.setResult(null);
                    } else {
                        param.setResult(Collections.emptyList());
                    }
                } else {
                    logDecision(param.method.getName(), "VISIBLE", new Object[]{intent});
                }
            }
        };
        XposedBridge.hookAllMethods(pm, "queryIntentActivities", callback);
        XposedBridge.hookAllMethods(pm, "queryIntentActivityOptions", callback);
        XposedBridge.hookAllMethods(pm, "resolveActivity", callback);
    }

    private static boolean isQQArgument(Object[] args) {
        return args != null && args.length > 0 && QQ.equals(args[0]);
    }

    private static boolean targetsQQ(Intent intent) {
        if (QQ.equals(intent.getPackage())) return true;
        ComponentName component = intent.getComponent();
        return component != null && QQ.equals(component.getPackageName());
    }

    private static boolean isLoginProbe() {
        boolean sdkFrame = false;
        boolean authFrame = false;
        boolean shareFrame = false;
        for (StackTraceElement frame : Thread.currentThread().getStackTrace()) {
            String cls = frame.getClassName();
            String method = frame.getMethodName().toLowerCase();
            if (cls.startsWith("com.tencent.tauth.") ||
                    cls.startsWith("com.tencent.open.") ||
                    cls.toLowerCase().contains("msdk")) {
                sdkFrame = true;
                if (method.contains("share")) shareFrame = true;
                if (method.contains("login") || method.contains("auth") ||
                        method.contains("isqqinstalled") || method.contains("supportssologin")) {
                    authFrame = true;
                }
            }
        }
        // Never hide QQ if the SDK stack is currently performing a share operation.
        return sdkFrame && authFrame && !shareFrame;
    }

    private static void logDecision(String api, String decision, Object[] args) {
        StringBuilder stack = new StringBuilder();
        StackTraceElement[] frames = Thread.currentThread().getStackTrace();
        int count = 0;
        for (StackTraceElement frame : frames) {
            String cls = frame.getClassName();
            if (cls.startsWith("com.tencent.") || cls.toLowerCase().contains("msdk")) {
                if (count++ > 0) stack.append(" <- ");
                stack.append(cls).append("#").append(frame.getMethodName());
                if (count >= 8) break;
            }
        }
        String line = TAG + ": " + decision + " " + api + " args=" +
                (args != null && args.length > 0 ? String.valueOf(args[0]) : "-") +
                " sdkStack=" + stack;
        Log.i(TAG, line);
        XposedBridge.log(line);
    }
}
