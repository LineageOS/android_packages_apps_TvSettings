# Android UI Automator Guide for TvSettings

## Overview & Architectural Guidance

This guide details how to use **Android UI Automator** and `adb` shell utilities to inspect, automate, and exercise the real user interface of **TvSettings** on physical TV devices and Android TV emulators.

UI Automator provides an XML representation of the on-screen view hierarchy, enabling developers and automated agents to locate TV UI elements, check TV focus states, verify layout bounds, and simulate remote control (D-Pad) button presses.

---

## 1. Building & Installing TvSettingsTwoPanelDebug

For development and UI testing, build the debug variant of two-panel TvSettings (`TvSettingsTwoPanelDebug`).

### 1.1 Target Lunch Configuration
Select a TV emulator or device lunch target (e.g., open-source TV emulator target):
```bash
# Example open-source Android TV x86 emulator target:
lunch sdk_tv_x86-trunk_staging-userdebug

# Or for ARM64 emulator targets:
lunch sdk_tv_arm64-trunk_staging-userdebug
```

### 1.2 Compiling the Module
Build `TvSettingsTwoPanelDebug` using the build system:
```bash
# Build via build_sdk or standard m command
m TvSettingsTwoPanelDebug
```

### 1.3 Installing onto Device or Emulator
Install the compiled APK onto the connected target:
```bash
adb install -r -g $OUT/system_ext/priv-app/TvSettingsTwoPanelDebug/TvSettingsTwoPanelDebug.apk
```
> [!NOTE]
> On `userdebug` target devices where `TvSettings` is pre-installed in `/system_ext/priv-app`, execute `adb root` and `adb remount` before replacing system packages if required.

---

## 2. Launching TvSettings via Intent Actions

The main package for TV Settings is `com.android.tv.settings`. You can launch the application directly or target specific settings sub-screens using explicit intents.

### 2.1 Main Settings Launch
Launch the main Settings activity:
```bash
# Launch by activity component:
adb shell am start -n com.android.tv.settings/.MainSettings

# Or launch by standard Settings action:
adb shell am start -a android.settings.SETTINGS
```

### 2.2 Specific Sub-Screen Intent Actions
Launch specific TvSettings screens directly using intent actions defined in `Settings/AndroidManifest.xml`:

| Sub-Screen | Intent Action | `adb` Command |
| :--- | :--- | :--- |
| **Network / Wi-Fi** | `android.settings.WIFI_SETTINGS` | `adb shell am start -a android.settings.WIFI_SETTINGS` |
| **Apps** | `android.settings.APPLICATION_SETTINGS` | `adb shell am start -a android.settings.APPLICATION_SETTINGS` |
| **Accessibility** | `android.settings.ACCESSIBILITY_SETTINGS` | `adb shell am start -a android.settings.ACCESSIBILITY_SETTINGS` |
| **Accounts & Sign-in** | `android.settings.ACCOUNT_SYNC_SETTINGS` | `adb shell am start -a android.settings.ACCOUNT_SYNC_SETTINGS` |
| **Device Preferences** | `android.settings.SYSTEM_UPDATE_SETTINGS` | `adb shell am start -a android.settings.SYSTEM_UPDATE_SETTINGS` |
| **Internal Storage** | `android.settings.INTERNAL_STORAGE_SETTINGS` | `adb shell am start -a android.settings.INTERNAL_STORAGE_SETTINGS` |
| **Two-Panel Root** | `com.android.tv.settings.action.NEW_SETTINGS` | `adb shell am start -a com.android.tv.settings.action.NEW_SETTINGS` |

---

## 3. View Hierarchy Inspection (`uiautomator dump`)

UI Automator dumps the active screen layout into an XML file on the device.

### 3.1 Capturing and Reading Hierarchy
Dump the layout to `/sdcard/window_dump.xml`:
```bash
# 1. Dump screen hierarchy on device
adb shell uiautomator dump /sdcard/window_dump.xml

# 2. View XML directly in console
adb shell cat /sdcard/window_dump.xml

# 3. Or pull file to host machine
adb pull /sdcard/window_dump.xml ./window_dump.xml
```

### 3.2 Key Node Attributes Explained
When analyzing the output of `window_dump.xml`, inspect these core XML attributes:

```xml
<node index="0" 
      text="Report history" 
      resource-id="com.android.tv.settings:id/decor_title" 
      class="android.widget.TextView" 
      package="com.android.tv.settings" 
      content-desc="" 
      checkable="false" 
      checked="false" 
      clickable="false" 
      enabled="true" 
      focusable="false" 
      focused="false" 
      scrollable="false" 
      bounds="[156,128][515,210]" />
```

- **`text`**: The visible label text of the view element (e.g. `"Report history"` or `"Network & Internet"`).
- **`resource-id`**: The fully qualified Android resource ID (e.g. `com.android.tv.settings:id/decor_title` or `android:id/title`).
- **`class`**: The Java class name of the layout widget (`android.widget.TextView`, `android.widget.GridView`, `android.widget.FrameLayout`).
- **`focused`**: **Crucial for TV UI.** Indicates whether the D-Pad focus currently highlights this specific element (`focused="true"` vs `focused="false"`).
- **`bounds`**: Spatial pixel coordinates formatted as `[left,top][right,bottom]`. Useful for spatial layout calculations and tap verification.
- **`scrollable`**: Indicates if the container (e.g. `GridView` or `HorizontalScrollView`) supports D-Pad scrolling (`scrollable="true"`).
- **`content-desc`**: Accessibility description string used by screen readers like TalkBack.

---

## 4. Capturing Screenshots

Capture the current frame buffer for visual layout verification:

```bash
# Capture frame buffer to device storage
adb shell screencap -p /sdcard/screen.png

# Pull image to host development machine
adb pull /sdcard/screen.png ./screen.png
```

---

## 5. Navigating TV UI with Remote Key Events

Unlike touch devices, Android TV interfaces rely on directional navigation (D-Pad) and hardware key events.

### 5.1 Essential TV Keycodes

| Remote Button | Keycode Constant | Key Code | `adb` Command |
| :--- | :--- | :--- | :--- |
| **D-Pad Up** | `KEYCODE_DPAD_UP` | `19` | `adb shell input keyevent 19` |
| **D-Pad Down** | `KEYCODE_DPAD_DOWN` | `20` | `adb shell input keyevent 20` |
| **D-Pad Left** | `KEYCODE_DPAD_LEFT` | `21` | `adb shell input keyevent 21` |
| **D-Pad Right** | `KEYCODE_DPAD_RIGHT` | `22` | `adb shell input keyevent 22` |
| **D-Pad Center / Select** | `KEYCODE_DPAD_CENTER` | `23` | `adb shell input keyevent 23` |
| **Back** | `KEYCODE_BACK` | `4` | `adb shell input keyevent 4` |
| **Home** | `KEYCODE_HOME` | `3` | `adb shell input keyevent 3` |
| **Settings** | `KEYCODE_SETTINGS` | `176` | `adb shell input keyevent 176` |

### 5.2 Example Automated Remote Navigation Sequence
Simulate navigating through TV Settings preferences:

```bash
# 1. Bring Main Settings to front
adb shell am start -a android.settings.SETTINGS

# 2. Navigate down 2 items
adb shell input keyevent KEYCODE_DPAD_DOWN
adb shell input keyevent KEYCODE_DPAD_DOWN

# 3. Select current item
adb shell input keyevent KEYCODE_DPAD_CENTER

# 4. Dump updated hierarchy to confirm navigation target
adb shell uiautomator dump /sdcard/window_dump.xml
```

---

## 6. Practical Workflow & Troubleshooting

> [!TIP]
> **Checking Focused View**: To quickly discover which element currently holds TV focus without searching the entire XML tree, grep for `focused="true"`:
> ```bash
> adb shell uiautomator dump /sdcard/window_dump.xml && adb shell cat /sdcard/window_dump.xml | grep -o 'node[^>]*focused="true"[^>]*'
> ```

> [!WARNING]
> **`UiTestAutomationBridge` null root node error**: If `uiautomator dump` returns `ERROR: null root node returned by UiTestAutomationBridge`, the system UI is either transitioning, displaying a secure window, or screen display is off. Send a `KEYCODE_WAKEUP` (224) command or retry after a brief delay.
