# Game Share Routing Findings

Date: 2027-01-02

## Confirmed device observations

- The neutral package identity `com.example.timsharebridge` preserves the game's native TIM login selection, but the game reports that QQ must be installed when the user invokes in-game sharing.
- The QQ package identity `com.tencent.mobileqq` satisfies the game's share-side QQ installation check, but causes the login flow to select the QQ path rather than the working native TIM path.
- The normal-profile generic Android share receiver experiment was built successfully in Actions run #78 (commit `c4a7922cb12a3353c5dc444dfb39cb9faa8add11`). The user tested the in-game share path and reported that it still cannot share.

## Interpretation

The generic `ACTION_SEND` / `ACTION_SEND_MULTIPLE` receiver is not sufficient for this game's current share path. The failure occurs before the bridge can receive a standard Android share intent, or the game uses a vendor SDK route that does not resolve through the generic intent filters. This observation does not yet identify the exact SDK method or component.

## Constraints

- Keep the working native TIM login implementation on `main` unchanged.
- Keep the game and TIM installed and running in the normal Android user/profile.
- No Root, no virtual container, no app import workflow.
- Do not change the bridge application ID to `com.tencent.mobileqq`; this regresses the tested TIM login path.
- Do not claim that generic intent filters solve QQ SDK's package/component checks.

## Required evidence for the next investigation

The exact installed game package for the tested build is needed for static inspection:
- Base APK, and any split APKs if the game is installed as an app bundle.
- If APK upload is impractical, provide the package name/version and a bug report or logcat captured while pressing the game's share button, including ActivityTaskManager/PackageManager and Tencent OpenSDK-related lines.

The next audit should identify:
1. Whether the game checks `com.tencent.mobileqq` by package visibility / `getPackageInfo` / `getApplicationInfo`.
2. Whether it checks QQ version/signature or resolves specific QQ OpenSDK activities/services.
3. Whether share is started through an explicit component, Tencent SDK API, or generic Android chooser.
4. Whether TIM is an officially supported share target in that exact SDK/game build.

No code-level bypass should be implemented until the call path and required protocol are identified. A normal third-party APK cannot generally alter another app's PackageManager results or inject code into its process on stock Android.
