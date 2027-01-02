# Rootless virtual share experiment

This branch is an isolated proof of concept. It does not change `main` or the already-tested native TIM login build.

## Intended layout

- Host Android: install a rootless virtualization host such as [VirtuAndroid](https://github.com/virtuandroid/VirtuAndroid).
- Guest container: install the official game APK, an official TIM APK, and the `fake-qq-client` APK.
- Host/module manager: install and enable `share-compat-module`, scoped only to the guest game.
- The module attempts to hide the guest QQ package only when the Tencent SDK stack is performing a login/authentication package probe. During share calls, QQ remains visible.
- The fake QQ activities accept common QQ OpenSDK entry component names and forward extracted text/URLs to the guest TIM app.

## Critical safety notes

1. **Never install the fake QQ APK in the normal Android host profile.** Its application ID is `com.tencent.mobileqq`; it is intended only for the isolated guest package namespace.
2. Install TIM inside the guest container too. A host-profile TIM installation is not guaranteed to be visible to guest applications.
3. This is not a production QQ client. It implements only a minimal share handoff and does not implement QQ authentication, signature verification, callback protocol, media upload, or Qzone semantics.
4. The hook currently uses stack-name heuristics for Tencent login/auth calls. The actual game call stack must be captured and tuned before it can be considered functional.
5. The module must be scoped only to the game. Do not enable it globally.
6. Rootless virtualization may be detected by the game or fail on vendor-specific Android 17 behavior. This branch has not yet been tested on the user's Xiaomi device.
7. The suggested VirtuAndroid host is GPL-3.0 and its upstream project notes restrictions inherited from VirtualApp. This branch does not bundle or redistribute that host.

## Test sequence

1. Install the rootless container host (separately) and confirm it launches on the device.
2. Create a guest environment and install the official game and TIM inside it.
3. Install `fake-qq-client` only into the guest.
4. Install `share-compat-module` in the host and enable it in the container's module manager, scoped only to the game.
5. Launch the game in the guest. Verify login first: the guest QQ package should be hidden for the Tencent login probe, allowing TIM selection.
6. Test game sharing. The guest QQ package should be visible for the share path and the fake QQ activity should hand the payload to guest TIM.
7. If login regresses or the game reports QQ missing, capture the container's module log (tag `TIMShareCompat`) before changing heuristics.

## Build outputs

GitHub Actions builds three debug APKs:
- Existing `app`: neutral-package TIMShareBridge; unchanged behavior.
- `share-compat-module`: rootless container hook module.
- `fake-qq-client`: virtual-only QQ share endpoint.

A successful CI build proves compilation only. It does not prove that the game uses the expected OpenSDK components or that the runtime hook can distinguish login from sharing.
