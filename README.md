# TIM Share Bridge

Minimal Android prototype for checking whether TIM is installed and testing Android text/link sharing explicitly targeted at TIM.

## Build
GitHub Actions builds a debug APK on every push to `main` and on manual workflow dispatch. Download the `TIMShareBridge-debug` artifact from the Actions run.

## Important limitation
This app does **not** modify or bypass another app's internal QQ-installation check, does not impersonate QQ, and does not hook Tencent SDK calls. If a game checks for the official QQ package before creating a share intent, this standalone app cannot intercept that check. The prototype only tests sharing initiated by itself.
