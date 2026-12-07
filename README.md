# BlackBars — Android Overlay Application

**Application ID:** `com.blackbars.app`  
**Minimum SDK:** Android 8.0 (API 26)  
**Target / Compile SDK:** Android 16 (API 36) with Android 17 forward compatibility  

## Architecture

- `model/OverlayRectangle.kt` — Immutable percentage-based rectangle model (`xPercent`, `yPercent`, `widthPercent`, `heightPercent`, `colorArgb = #000000`, `opacityPercent = 100%`).
- `overlay/OverlayGeometry.kt` — Converts screen percentages to exact pixel coordinates across the full physical display.
- `overlay/DisplayBoundsProvider.kt` — Reads full physical display metrics (`WindowManager.maximumWindowMetrics` on API 30+, `Display.getRealMetrics` on API 26–29).
- `overlay/OverlayWindowController.kt` — Creates and updates `TYPE_APPLICATION_OVERLAY` windows with `PixelFormat.OPAQUE`, window/view alpha fixed at `1.0`, and a dedicated view that paints `#FF000000` with SRC compositing (replaces destination pixels rather than blending). It also uses `FLAG_NOT_FOCUSABLE`, `FLAG_NOT_TOUCHABLE`, `FLAG_LAYOUT_IN_SCREEN`, `FLAG_LAYOUT_NO_LIMITS`, `fitInsetsTypes = 0` (API 30+), and `LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS` (API 30+).
- `service/OverlayForegroundService.kt` — Foreground service (`specialUse`) with persistent notification (`BlackBars` / `Black overlays are currently active.`) and a `Stop Overlays` action button. Survives activity closure and adapts to device rotation / display size changes.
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
