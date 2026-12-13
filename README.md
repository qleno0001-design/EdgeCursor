# EdgeCursor

**EdgeCursor** is a lightweight, privacy-first Android Accessibility utility designed to restore full screen reachability on devices with unresponsive or damaged touch zones. Built with a decoupled core engine and a restrained **Dark Luxury** visual language (Obsidian `#0F172A` & Champagne Gold `#E2B857`), it provides high-precision cursor control and exact 1-page scrolling without obstructing screen content.

---

## Key Features

* **Split-Zone Edge Triggers:** Dual rounded-edge trigger bars positioned along the lower-middle 25% of the left and right screen edges (shifted up by 5% to avoid bottom keyboard keys and system navigation gestures).
* **Precision Reticle & Q-Ship HUD:**
  * **Upper Half (Click & Long-Press):** Swipe out and release to perform an instant **Click**. Hold still for `1.5s` (reticle shifts to Amethyst `#B39DDB`) to trigger a **Long-Press** for context menus or text selection.
  * **Lower Half (Exact 1-Page Flip):** Flick upward or downward to execute a center-screen vertical swipe (`70%` viewport height) with a **Zero-Velocity Brake Path** that eliminates fling inertia for accurate single-page reading.
* **Quick Settings Tile Integration:** Toggle edge triggers on or off directly from the Android Quick Settings panel (`EdgeCursor: ON / OFF`).
* **Adaptive Ergonomics:** Automatically recalibrates trigger dimensions and cursor axis scaling when switching between Portrait and Landscape orientations. Tap any working area inside the main app to reposition the control card.
* **Zero-Permission Privacy:** Operates strictly via `canPerformGestures="true"` with `canRetrieveWindowContent="false"`—never reads screen text, passwords, or personal data.

---

## Architecture & Project Structure

```text
app/src/
├── main/
│   ├── java/com/custom/edgecursor/
│   │   ├── CursorEngine.kt         # Pure Kotlin state & coordinate math (100% unit-testable)
│   │   ├── CursorOverlayView.kt    # Low-allocation 2D Canvas HUD (Q-Ship reticle & page badge)
│   │   ├── EdgeCursorService.kt    # AccessibilityService & GestureDescription dispatcher
│   │   ├── EdgeTileService.kt      # Android Quick Settings Tile controller
│   │   └── MainActivity.kt         # Setup status, gesture toggles & adaptive card UI
│   └── res/
│       ├── drawable/               # Adaptive icon layers & Quick Settings vector icon
│       ├── mipmap-anydpi-v26/      # Adaptive launcher icon definitions
│       └── xml/                    # AccessibilityService configuration
└── test/
    └── java/com/custom/edgecursor/
        └── CursorEngineTest.kt     # JUnit verification for click, long-press & page-flip math
```

---

## Build & Installation

### Automated CI Build (GitHub Actions)
Every push to `main` automatically runs unit tests (`gradle testDebugUnitTest`) before packaging the APK (`gradle assembleDebug`).
1. Navigate to the **Actions** tab of this repository.
2. Select the latest completed workflow run.
3. Download the **`EdgeCursor-APK`** artifact, extract it, and install the APK on your Android device (Android 8.0 / API 26+).

### Setup on Device
1. Open **EdgeCursor** and tap **Enable EdgeCursor**.
2. Locate **EdgeCursor** under *Installed Apps / Downloaded Services* in Android **Accessibility Settings** and switch it **ON**.
3. *(Optional)* Pull down the Android notification shade, edit your Quick Settings tiles, and drag the **EdgeCursor** tile to your active panel for one-tap visibility toggling.

---

## Engineering Standards
This project follows the core architectural, testing, and release practices documented in [`ENGINEERING_GUIDELINES.md`](./ENGINEERING_GUIDELINES.md).
