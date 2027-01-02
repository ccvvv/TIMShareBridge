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


## Upstream integration audit (2027-01-02)

The upstream source was inspected directly. This confirms that integration is a source-level port, not a dependency drop-in:

- Upstream Gradle settings include five modules: `:virtual-core`, `:app`, `:launcher`, `:xposed-core`, and `:shared-helper`.
- Its host app currently uses namespace `io.virtualapp`, applicationId `io.va.exposed64`, compileSdk 37, targetSdk 37, Java 21, and AGP 9.3.1.
- The current TIMShareBridge app uses a different namespace/applicationId, compileSdk 35, Java 17, and AGP 8.9-era configuration. The two build configurations cannot safely be combined by merely adding one Gradle dependency.
- Upstream `.gitmodules` declares LSPlant and xz-embedded submodules. CI must check out submodules recursively.
- Upstream host app already depends on the four engine modules and contains the guest installer/launcher/module-management activities. Reusing this host is more reliable than trying to reimplement VirtualApp internals in the current small app.
- The upstream host contains an embedded Vector Manager APK asset. It must be audited whether it is required for the selected guest hook path or whether the needed hook runtime can be initialized internally; the product must not ask the user to install a second APK.
- The upstream manifest has its own Application class, launcher activity, permissions, providers/receivers and task affinities. These must be merged deliberately with TIMShareBridge's app identity and UI, not copied blindly.

### Safe next implementation sequence

1. Pin an exact upstream commit and import its source tree/modules/submodules into this experiment branch.
2. Keep the final applicationId stable and unique (do not use `com.tencent.mobileqq` for the host).
3. Reconcile AGP/Kotlin/Java/SDK versions and native toolchain in CI; build the upstream host unchanged first as a baseline.
4. Port TIMShareBridge screens and the game-specific package-visibility/share logic into the host runtime. Register the fake QQ endpoint inside the guest package namespace rather than as a host-installed APK.
5. Produce one host APK artifact only. Verify its manifest/package identity and inspect the APK contents to ensure no second installable companion APK is required.
6. Only then begin on-device tests. A successful host build is not proof that the game works in the guest.


## Pinned upstream runtime findings (2027-01-02)

The implementation baseline is pinned to VirtuAndroid commit `06ca38b925d3d038cdfabee25cce7196ca03e00d` (upstream master at the time of this audit). Do not build against a floating branch head.

The source inspection resolves the earlier uncertainty about the rootless hook path:

- `XApp.attachBaseContext()` starts `VirtualCore`; `onCreate()` initializes it with `BaseVirtualInitializer`.
- `NewHomeActivity.installXposed()` extracts `VectorManager_2.2.apk_` from the host APK assets, validates its MD5, and installs it using `VirtualCore.installPackage(...)`. The manager is installed into the virtual package namespace; the user is not asked to install a companion manager APK in the phone's normal profile.
- `ModuleViewModel` obtains the manager binder through `VHookClient.getVectorManager()` and exposes per-module guest access/scope controls.
- The hook implementation is part of the upstream `:xposed-core` module, which builds native code with CMake/NDK and links LSPlant-related components. This is distinct from installing the standalone Vector Zygisk framework; the latter's separate installation guide requires Magisk/KernelSU and must not be confused with VirtuAndroid's integrated guest runtime.
- Therefore the upstream source architecture is compatible with the intended no-Root / single-host-APK direction in principle. This is source-level confirmation only; no Xiaomi 14 Pro / API 37 runtime test has yet been performed.

### Critical package-visibility issue to resolve during port

Upstream `BaseVirtualInitializer.onServerProcess()` calls `addVisibleOutsidePackage("com.tencent.mobileqq")`, making the host QQ package visible from the guest. The current TIMShareBridge experiment needs a virtual QQ compatibility package inside the guest, while preserving the already validated native TIM login selection. This upstream default must be reviewed and likely changed for the game-specific profile; otherwise host QQ visibility can collide with or bypass the guest fake-QQ endpoint. The guest must also contain the official TIM app, since the current upstream visible-outside package list does not include `com.tencent.tim`.

The integrated implementation must retain module scoping to the game only. Do not globally enable package interception for all guest apps.

### Current repository state after this audit

The experiment branch still contains the earlier three-module prototype and its workflow still emits three APKs. The upstream engine has not yet been imported, so there is not yet a one-APK build. This section records verified source behavior and the exact baseline for the next integration change; it is not a claim of completed integration.


## Runtime integration details verified from upstream APIs (2027-01-02)

Further source inspection confirms the concrete guest module-management APIs:

- `VirtualCore.startup(context)` installs VirtualApp service/package-manager hooks and attaches `VHookClient`.
- The upstream module screen obtains the Vector manager Binder through `VHookClient.getVectorManager()` and `IManagerService`.
- It enables a module with `setModuleEnabled(packageName, true)` and restricts it to selected guest package/user pairs with `setModuleScope(packageName, List<ScopeEntry>)`. This provides a concrete path to scope the compatibility hook to the game only.
- Upstream `BaseVirtualInitializer.onServerProcess()` exposes the host's real `com.tencent.mobileqq` and other social apps to the guest. The TIMShareBridge fork must remove the QQ visibility entries and instead ensure that the game resolves the virtual guest QQ package. The real host TIM package is not on that visibility list; the official TIM APK should be imported into the guest.
- Upstream `NewHomeActivity.installXposed()` auto-installs the embedded Vector Manager APK into the guest namespace after validating its MD5. Thus the product can keep one user-installed host APK while provisioning the internal manager automatically.

This supports a single-host-APK packaging strategy: bundle the compatibility-module APK and fake-QQ endpoint APK as internal assets, extract them privately, and install them through `VirtualCore.installPackage` into the guest. The user must never install those embedded APKs in the normal Android profile. This is a proposed port plan, not yet implemented; package install, activation, scope persistence, and game behavior still require code changes and device tests.

## CI baseline correction

The first pinned upstream baseline workflow failed before Gradle because `android-actions/setup-android@v3` attempted to install the obsolete SDK package named `tools`. The workflow was corrected to use the runner's Android SDK directly and install the pinned platform/NDK/CMake packages with `sdkmanager`. The corrected run is tracked separately; no upstream APK build success is claimed until it completes.
