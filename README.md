# NothingHybrid (Phase 1 Scaffold)

Modular **Nothing OS 5.0 (Android 17)** customization suite for **Nothing Phone (2a)**, built on the modern **`libxposed` API 101/102** (**Vector / LSPosed 2**) with Kotlin and Jetpack Compose.

Inspired by the feature concepts of **Nothing2Something**, **NothingKit**, and **Nothing Tweaks** — cleanly re-architected as isolated feature modules with per-scope crash guarding and zero legacy `XposedHelpers` dependencies.

## Project Structure

- `core/` — `HookModule` contract, `FeatureCatalog`, `FeatureRegistry`, `CrashGuard`, `ReflectHelper`, `HookLogger`
- `hook-launcher/` — `com.nothing.launcher` live diagnostics probe + Phase 2 stubs
- `hook-systemui/` — `com.android.systemui` live diagnostics probe + Phase 3–5 stubs
- `hook-framework/` — `system` (`system_server`) Phase 3/5 stubs
- `hook-settings/` — `com.android.settings` Phase 4 stub
- `app/` — Nothing-themed OLED Jetpack Compose config UI, single `XposedServiceHelper` listener, `HybridEntry` (`XposedModule`), and `META-INF/xposed/` descriptors

## Requirements

- Rooted **Nothing Phone (2a)** on **Nothing OS 5.0 (Android 17)** (`KernelSU` / `Magisk` / `APatch`)
- **Vector** or **LSPosed 2** supporting **`libxposed` API 101/102**
- A backup launcher (e.g., Lawnchair) installed before testing Launcher hooks

## Build & Unit Tests

```bash
./gradlew :core:testDebugUnitTest :app:assembleDebug
```

*(Built with AGP `8.13.0` + Gradle `8.13` against Android 17 `platforms;android-37.0`. Uses `compileOnly("io.github.libxposed:api:102.0.0")` so the API JAR is never bundled in DEX, and `implementation("io.github.libxposed:service:102.0.0")` for `RemotePreferences`.)*

## Verify Phase 1 on Phone (2a)

1. Install the debug APK and enable **NothingHybrid** in Vector / LSPosed 2.
2. Enable scope **`com.nothing.launcher`** first (safest scope — no bootloop risk).
3. Open **NothingHybrid** app → verify the status pill turns green with your API version (101/102).
4. Tap **RESTART LAUNCHER** and run:
   ```bash
   adb logcat -s NothingHybrid
   ```
   You should see `Attached to com.nothing.launcher <version> | API=102`.

## Next Step (Phase 2 Mapping)

Pull exact APKs from your Phone (2a) NOS 5.0 build:

```bash
chmod +x scripts/pull_nos5_apks.sh
./scripts/pull_nos5_apks.sh
```

Inspect `nos5_apks/com.nothing.launcher.apk` in `jadx-gui` and map the real classes/methods before replacing the `PendingLauncherHook` stubs in `hook-launcher/`.
