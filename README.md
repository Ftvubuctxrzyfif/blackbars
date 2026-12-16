# Black IT — Android Overlay Application

**Application ID:** `com.blackbars.app`  
**Minimum SDK:** Android 8.0 (API 26)  
**Target / Compile SDK:** Android 16 (API 36) with Android 17 forward compatibility  

## Architecture

- `model/OverlayRectangle.kt` — Immutable percentage-based rectangle model (`xPercent`, `yPercent`, `widthPercent`, `heightPercent`, `colorArgb = #000000`, `opacityPercent = 100%`).
- `overlay/OverlayGeometry.kt` — Converts screen percentages to exact pixel coordinates across the full physical display.
- `overlay/DisplayBoundsProvider.kt` — Reads full physical display metrics (`WindowManager.maximumWindowMetrics` on API 30+, `Display.getRealMetrics` on API 26–29).
- `overlay/OverlayWindowController.kt` — Creates and updates `TYPE_APPLICATION_OVERLAY` windows with `PixelFormat.OPAQUE`, window/view alpha fixed at `1.0`, and a dedicated view that paints `#FF000000` with SRC compositing (replaces destination pixels rather than blending). It also uses `FLAG_NOT_FOCUSABLE`, `FLAG_NOT_TOUCHABLE`, `FLAG_LAYOUT_IN_SCREEN`, `FLAG_LAYOUT_NO_LIMITS`, `fitInsetsTypes = 0` (API 30+), and `LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS` (API 30+).
- `service/OverlayForegroundService.kt` — Foreground service (`specialUse`) with persistent notification (`Black IT` / `Black overlays are currently active.`) and a `Stop Overlays` action button. Survives activity closure and adapts to device rotation / display size changes.
- `data/OverlayConfigSerializer.kt` & `OverlayRepository.kt` — Local JSON persistence in private `SharedPreferences`.
- `ui/` — Jetpack Compose UI with rectangle list, selection, X/Y/Width/Height sliders (0–100%) with numeric percentages, live full-screen preview, permission banner, and start/stop/save/reload controls.

## Full-Screen Coverage & Android OS Restrictions

`BlackBars` positions overlays against the full physical display bounds (`maximumWindowMetrics` / `getRealMetrics`) rather than application content bounds, allowing placement across the main display area, status bar area, navigation bar area, screen edges, and display cutout areas where permitted.

Android OS security rules prevent ordinary `TYPE_APPLICATION_OVERLAY` windows from obscuring:
- System permission and security confirmation dialogs
- The lock screen / keyguard
- The notification shade and quick settings panel
- Windows protected with `Window.setHideOverlayWindows(true)`

## Build & Install

```bash
# Build debug APK
./gradlew assembleDebug

# Run unit tests
./gradlew testDebugUnitTest

# Install on connected Android device via ADB
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## BlackBars Quick Settings clone

This build uses the separate application ID `com.blackbars.app.quicksettings` so it can be installed alongside the original `com.blackbars.app` app. The app includes a button to request adding the BlackBars tile to Android Quick Settings (Android 13+). After installation, open the app and tap **Add BlackBars to Quick Settings**, then accept Android's system prompt. You can also move the tile next to Wi-Fi and Bluetooth from the Quick Settings edit screen.

Overlay windows use opaque black (`PixelFormat.OPAQUE`, `0xFF000000`, alpha `1.0`) and are touchable; their touch listener consumes touches. `FLAG_NOT_TOUCHABLE` is intentionally not used.


## Per-app visibility (development build)

The development build adds an **App Visibility** section. By default, BlackBars remains allowed in apps as before. You can mark individual launchable apps as blocked; the overlay service then hides the black rectangles while one of those apps is in the foreground and restores them when you switch to an allowed app. BlackBars also hides its own overlays while its settings screen is open.

To use this feature, grant **Usage Access** from the App Visibility section when Android opens the Usage Access settings page. This permission is used only to detect which app is currently in the foreground. Your blocked-app choices are stored locally on the device.

The development APK uses application ID `com.blackbars.app.quicksettings.dev` so it can be installed alongside the existing build for testing.


## Version 2.0 changes
- Automatically hides overlays on the device Home/Launcher screen.
- Adds app visibility exclusions using Usage Access.
- Adds per-app rectangle profiles: save and load a dedicated layout for each selected app.
- Keeps overlay rendering fully opaque black (`#FF000000`, alpha 1.0, `PixelFormat.OPAQUE`).
- Touch-through is intentionally not enabled: Android's untrusted-overlay touch restrictions can prevent reliable pass-through, and opaque rendering remains the priority.
