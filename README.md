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

1. Install the signed APK and enable **NothingHybrid** in Vector / LSPosed 2.
2. All recommended scopes (`com.nothing.launcher`, `com.android.systemui`, `com.android.settings`, `system`) are **auto-selected automatically** via `staticScope=true` in `META-INF/xposed/module.prop` (no manual ticking needed).
3. Open **NothingHybrid** app → verify the status pill turns green with your API version (101/102).
4. Tap **RESTART LAUNCHER** and run:
   ```bash
   adb logcat -s NothingHybrid
   ```
   You should see `Attached to com.nothing.launcher <version> | API=102`.

## Phase 2 Status (Nothing Launcher)

| Hook | Strategy | Status |
| :--- | :--- | :--- |
| `LauncherDiagnosticsHook` | `Application.onCreate()` probe | Live |
| `LauncherLandscapeHook` | `Activity.onCreate()` + `setRequestedOrientation()` | Live (OS-update resilient) |
| `LauncherGestureHook` | `Activity.dispatchTouchEvent()` + `GestureDetector` | Live (Double-tap & Swipe-down) |
| `LauncherGridAndLabelHook` | AOSP Launcher3 `InvariantDeviceProfile` / `BubbleTextView` | Live candidate hook + safe fallback |
| `LauncherMonoIconHook` | `BubbleTextView.setIcon(Drawable)` + `ColorMatrixColorFilter` | Live candidate hook + safe fallback |
| `launcher_drawer_folders` | Config UI + JSON codec + `AllAppsContainerView` probe | Pending Phone (2a) NOS 5.0 mapping |
| `launcher_widget_stack` | Dot-indicator config + `LauncherAppWidgetHostView` probe | Pending Phone (2a) NOS 5.0 mapping |

## Phase 3 Status (Recents, Corner Radius & Blur/Lucent)

| Hook | Scope | Strategy | Status |
| :--- | :--- | :--- | :--- |
| `FrameworkCornerRadiusHook` | `system` (`system_server`) | Cached `Resources.getDimensionPixelSize()` for `rounded_corner_radius*` | Live (reboot after toggle) |
| `SystemUiBlurAndLucentHook` | `com.android.systemui` | `Window.setBackgroundBlurRadius()` + `LayoutParams.setBlurBehindRadius()` w/ thermal cap | Live |
| `SystemUiRecentsExtrasHook` | `com.android.systemui` | `RecentsView` / `TaskView` / `OverviewActionsView` probe + RAM helper | Pending NOS 5.0 mapping |

## Phase 4 Status (SystemUI & Settings Integration)

| Hook | Scope | Strategy | Status |
| :--- | :--- | :--- | :--- |
| `SystemUiSplitShadeHook` | `com.android.systemui` | Top-edge left/right ratio via `SystemUiMath.resolveShadeTarget` | Candidate hook + safe fallback |
| `SystemUiStatusBarIconsHook` | `com.android.systemui` | `StatusBarIconControllerImpl.setIconVisibility()` slot filter | Live candidate hook |
| `SystemUiHybridClockHook` | `com.android.systemui` | `Clock.updateClock()` Ndot/monospace typeface + optional seconds | Live candidate hook |
| `SystemUiMonoNotifIconsHook` | `com.android.systemui` | `StatusBarIconView` `ColorMatrixColorFilter` monochrome tint | Live (protective) |
| `SettingsShortcutHook` | `com.android.settings` | Monochrome shortcut card injected on `SettingsHomepageActivity` | Live (protective) |

## Phase 5 Status (Phone 2a Extras)

| Hook | Scope | Strategy | Status |
| :--- | :--- | :--- | :--- |
| `SystemUiLiveGlyphBridgeHook` | `com.android.systemui` | `NotificationListenerService.onNotificationPosted()` → `GLYPH_PROGRESS` broadcast (24 segments, quiet hours, brightness cap) | Live (protective) |
| `FrameworkRefreshRateHook` | `system` (`system_server`) | `WindowState` candidate hook applying per-app 60/90/120Hz & Away Time Focus throttling | Live candidate hook |

## Phase 6 Status (Backup & Release Prep)

- **Backup Export / Import:** Full schema-versioned JSON snapshot (`BackupCodec`) using Android SAF (`CreateDocument` / `OpenDocument` — zero storage permissions).
- **Signed Release Build:** Optional `keystore.properties` support in `app/build.gradle.kts` (`1.0.0-rc1`, `versionCode = 2`), CI builds both debug & unsigned release APKs.
- See [RELEASE_GUIDE.md](RELEASE_GUIDE.md) for keystore setup, Phone (2a) testing checklist, and recovery steps.

## Next Step (Phone 2a NOS 5.0 APK Mapping)

Pull exact APKs from your Phone (2a) NOS 5.0 build:

```bash
chmod +x scripts/pull_nos5_apks.sh
./scripts/pull_nos5_apks.sh
```

Inspect `nos5_apks/com.nothing.launcher.apk` and `com.android.systemui.apk` in `jadx-gui` to finalize exact mappings for `launcher_drawer_folders`, `launcher_widget_stack`, and `recents_pill_extras`.

## License

MIT — inspired conceptually by **Nothing2Something**, **NothingKit**, and **Nothing Tweaks**, cleanly re-implemented from scratch on `libxposed` API 101/102.
