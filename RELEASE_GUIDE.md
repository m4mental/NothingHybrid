# NothingHybrid Release & Phone (2a) Testing Guide

## 1. Create a Release Keystore (One-Time)

```bash
keytool -genkeypair -v \
  -keystore release.jks \
  -keyalg RSA -keysize 2048 -validity 10000 \
  -alias nothinghybrid
```

Copy `keystore.properties.example` to `keystore.properties` and set your passwords. Both files are already listed in `.gitignore`.

## 2. Build Signed Release APK

```bash
./gradlew :core:testDebugUnitTest :app:assembleRelease
```

Output:
- Signed APK (with `keystore.properties`): `app/build/outputs/apk/release/app-release.apk`
- Unsigned APK (without `keystore.properties`): `app/build/outputs/apk/release/app-release-unsigned.apk`

## 3. Phone (2a) Nothing OS 5.0 Verification Checklist

1. Install a backup launcher (e.g. Lawnchair) before enabling `com.nothing.launcher`.
2. Enable **NothingHybrid** in **Vector** or **LSPosed 2** (`libxposed` API 101/102).
3. Test scopes incrementally:
   - `com.nothing.launcher` → Force-stop Launcher → verify `LauncherDiagnosticsHook`, Landscape, Gestures, Grid/Labels, Mono Icons.
   - `com.android.settings` → open Settings → verify NothingHybrid banner appears at the top.
   - `com.android.systemui` → Restart SystemUI → verify Blur/Lucent cap, Status Bar hidden slots, Hybrid Clock, Mono Notification Icons, LiveGlyphBridge broadcast.
   - `system` (`system_server`) → **last**, reboot required → verify Corner Radius & Per-App Refresh rules.
4. Capture diagnostics if any hook logs `AWAITING_MAPPING`:
   ```bash
   adb logcat -s NothingHybrid
   ```
5. Pull exact APKs with `./scripts/pull_nos5_apks.sh` and inspect in `jadx-gui` to replace any remaining candidate probes (`launcher_drawer_folders`, `launcher_widget_stack`, `recents_pill_extras`).

## 4. Recovery

- **Launcher crash:** Switch to backup launcher → disable module → `adb shell am force-stop com.nothing.launcher`.
- **SystemUI / Framework issue:** Disable NothingHybrid via Vector / LSPosed 2 (or KernelSU/Magisk/APatch rescue) and reboot.

## 5. Attributions

Conceptually inspired by:
- **Nothing2Something** (`Dr-Essence/Nothing2Something`)
- **NothingKit** (`io.github.kev1nweng.nothingkit`)
- **Nothing Tweaks** (`com.souleven.nothingos`)
- **libxposed** modern API/service (Apache-2.0)

All code in NothingHybrid is cleanly re-implemented from scratch under the MIT License.
