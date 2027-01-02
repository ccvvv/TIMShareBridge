# Single-APK rootless container architecture

## Product requirement

The deliverable must be exactly one installable Android application: TIMShareBridge. The user must not install VirtuAndroid, a separate Xposed module APK, or a fake-QQ APK as companion applications. The game APK and official TIM APK are user-imported payloads, not components the project redistributes.

## Architecture decision

Use VirtuAndroid as the virtualization-engine source/base, not as a separately installed host. Its upstream repository is a complete Android project with one host `:app` module and engine/runtime modules (`:virtual-core`, `:launcher`, `:xposed-core`, `:shared-helper`). Integrate the existing TIMShareBridge UI and game-specific compatibility logic into that host application. The resulting build must expose one applicationId and produce one installable APK.

Upstream:
- https://github.com/virtuandroid/VirtuAndroid
- Upstream README describes VirtualApp-based app virtualization and Vector-based legacy Xposed injection, including Android 5–17 support.
- Upstream build uses Git submodules and requires CMake 3.31.6 plus NDK 29.0.14206865.

## Runtime design

1. TIMShareBridge owns the virtual app manager and guest package namespace.
2. The user imports the official game APK and official TIM APK into the guest.
3. The QQ compatibility endpoint is installed/registered only in the guest package namespace. It must never be installed in the phone's normal Android profile.
4. Login/share package-visibility isolation is implemented inside the guest runtime and scoped to the game process. Do not require a separately installed Xposed module.
5. The compatibility endpoint forwards supported share payloads to guest TIM. Implement payload handling only after capturing the game's actual runtime intent/component contract; do not claim full QQ SDK compatibility from text-only forwarding.
6. The existing native TIM login path remains the reference behavior. Do not reintroduce the old AgentActivity transparent login proxy.

## Migration from the current three-APK prototype

The existing `:share-compat-module` and `:fake-qq-client` modules are proof-of-concept code only. They are not acceptable end-user installation requirements. Port their relevant logic into the integrated host/guest runtime, then remove the standalone APK outputs from the user-facing build.

The current experiment workflow run #63 successfully compiled three APKs. That proves only that the prototype modules compile; it is not a deliverable and does not prove runtime compatibility.

## Acceptance criteria

- CI produces exactly one installable TIMShareBridge APK.
- Installing that APK alone is sufficient to open the container manager; no VirtuAndroid companion app or Xposed manager is required.
- The user can import the game and TIM into the guest.
- The fake QQ package is visible only inside the guest and can be scoped to the game.
- On the target Xiaomi 14 Pro / Android API 37, game login still selects TIM and completes authorization.
- Game sharing launches the guest compatibility endpoint and hands supported content to guest TIM.
- Main branch remains unchanged until both login and sharing pass real-device testing and the user explicitly authorizes merge.

## Licensing and build gate

VirtuAndroid is GPL-3.0 and its upstream README points to an upstream declaration restricting commercial use. Before redistributing a combined build, preserve required notices and verify the applicable licensing/usage terms. Do not silently copy or bundle upstream code before this review.

The upstream build also depends on Git submodules, CMake 3.31.6, and NDK 29.0.14206865. CI must initialize submodules and install those exact native build tools before attempting the integrated build. A plain Gradle dependency or APK bundling step is not an equivalent substitute for integrating the virtualization engine.
