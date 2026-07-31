# Settings Slices Writing Guide

## Header & Architectural Guidance

**Vendor-specific extensions that do not apply to all AOSP-based devices MUST be implemented as Slices.**

Embedding vendor or device-specific settings via Slices keeps the core TV Settings codebase clean, maintainable, and uncoupled from hardware-specific implementations. It also allows OEMs and partner applications to surface custom settings dynamically without requiring system image modifications or OTA updates for every UI change.

> [!IMPORTANT]
> **Fork Notice**: Settings Slices in TvSettings are a custom fork of OS (`android.app.slice`) and Jetpack (`androidx.slice`) slices.
> **All new code MUST use the TvSettings fork** under `com.android.tv.twopanelsettings.slices` (and `com.android.tv.settings.slice` where applicable). **Do NOT use now-deprecated system (`android.app.slice`) or Jetpack (`androidx.slice`) classes.**

---

## 1. Core Slice Development

### 1.1 Overview & Provider Base
To implement a settings slice, extend [TvSettingsSliceProvider](https://cs.android.com/android/platform/superproject/main/+/main:packages/apps/TvSettings/TwoPanelSettingsLib/src/com/android/tv/twopanelsettings/slices/TvSettingsSliceProvider.java) and override `createSlice(PreferenceSliceBuilder builder, Uri sliceUri)`:

```java
public class CustomVendorSliceProvider extends TvSettingsSliceProvider {

    @Override
    protected boolean createSlice(PreferenceSliceBuilder builder, Uri sliceUri) {
        if (!isDataReady()) {
            // Returns false or calls builder.setNotReady() if data is loading asynchronously.
            return false;
        }

        builder.addScreenTitle(
            new RowBuilder()
                .setTitle("Vendor Settings")
                .setPageId(TvSettingsEnums.VENDOR_SETTINGS_PAGE)
        );

        builder.addPreference(
            new RowBuilder()
                .setKey("vendor_feature_toggle")
                .setTitle("Feature Toggle")
                .addSwitch(getToggleIntent(), isFeatureEnabled())
        );

        return true;
    }
}
```

### 1.2 Reference Implementation
For a production example of a multi-preference slice provider handling dynamic Bluetooth device state, callbacks, and intent dispatching, examine [ConnectedDevicesSliceProvider.java](https://cs.android.com/android/platform/superproject/main/+/main:packages/apps/TvSettings/Settings/src/com/android/tv/settings/accessories/ConnectedDevicesSliceProvider.java).

### 1.3 XML Preference Declarations
Settings slices can be declared directly in `R.xml` preference layout files:

- **[SlicePreference](https://cs.android.com/android/platform/superproject/main/+/main:packages/apps/TvSettings/TwoPanelSettingsLib/src/com/android/tv/twopanelsettings/slices/SlicePreference.java)**: Represents a preference item that opens a full slice sub-page when selected.
- **[EmbeddedSlicePreference](https://cs.android.com/android/platform/superproject/main/+/main:packages/apps/TvSettings/TwoPanelSettingsLib/src/com/android/tv/twopanelsettings/slices/EmbeddedSlicePreference.kt)**: Embeds slice items directly into the host preference screen (inline toggles, dynamic rows, or injected categories).

Example declaration in `R.xml` (e.g., `preview_display_vendor.xml`):
```xml
<com.android.tv.twopanelsettings.slices.EmbeddedSlicePreference
    android:key="vendor_display_settings"
    android:fragment="com.android.tv.twopanelsettings.slices.SliceFragment"
    custom:uri="@string/vendor_display_settings_slice_uri"
    custom:isPreferenceVisible="false" />
```

---

## 2. Updatable Settings Slices

### 2.1 Concept & Architecture
Updatable settings slices allow core pages (such as Main Settings, System, Display & Sound) to be augmented or rearranged dynamically. 
The core orchestration is handled by [MainFragment](https://cs.android.com/android/platform/superproject/main/+/main:packages/apps/TvSettings/Settings/src/com/android/tv/settings/MainFragment.kt) and [SliceShard](https://cs.android.com/android/platform/superproject/main/+/main:packages/apps/TvSettings/TwoPanelSettingsLib/src/com/android/tv/twopanelsettings/slices/SliceShard.kt).

Key characteristics of updatable slices:
1. **Serializable Structure with `Intent`s**: Updatable slices use standard `Intent`s rather than `PendingIntent`s because the slice metadata structure is serialized and **cached persistently** on disk by TV Settings.
2. **Persistent Caching**: To minimize boot latency and slice resolution overhead, updatable slice screens are persistently cached. They are re-fetched only when:
   - TV Settings, the slice host app, or an app referenced by `addFromSliceUri` is updated.
   - The system language/locale changes.
   - Explicitly invalidated by calling `TvSettingsSliceProvider.invalidatesCachedSlices(Context context)`.

### 2.2 Prepending and Appending Settings
Updatable slice providers can inherit standard Google settings using `addFromSliceUri()` and then append or prepend OEM-specific categories or rows around them:

```kotlin
class MainSettingsSliceProvider : TvSettingsSliceProvider() {
    override fun createSlice(sliceBuilder: PreferenceSliceBuilder, sliceUri: Uri): Boolean {
        // 1. Load base Google settings at the top
        sliceBuilder.addFromSliceUri(requireContext(), Uri.parse(GOOGLE_SETTINGS_URI))

        // 2. Append OEM custom category & preferences at the end
        val oemCategory = RowBuilder().apply {
            className = "androidx.preference.PreferenceCategory"
            title = "Custom Hardware Settings"
            key = "oem_custom_category"
            properties = Bundle().apply { putBoolean("orderingAsAdded", true) }
        }

        val pictureSetting = RowBuilder().apply {
            key = "oem_picture_settings"
            title = "Picture Enhancements"
            setAction(Intent("com.vendor.action.PICTURE_SETTINGS"))
        }
        oemCategory.addPreference(pictureSetting)

        sliceBuilder.addPreference(oemCategory)
        return true
    }

    companion object {
        const val GOOGLE_SETTINGS_URI =
            "content://com.google.android.libraries.tv.widgets.updatablesettings.sliceprovider/main_prefs_x"
    }
}
```
*See complete sample at [MainSettingsSliceProvider.kt](https://cs.android.com/android/platform/superproject/main/+/main:packages/apps/TvSettings/TwoPanelSettingsLib/samples/updatablesettings/src/com/example/updatablesettings/MainSettingsSliceProvider.kt).*

### 2.3 Inserting Slices in the Middle of a Page
To insert a slice between existing preferences in an `R.xml` page:
1. Add an `EmbeddedSlicePreference` or `SlicePreference` in `R.xml` with a default **empty URI string resource** (e.g., `@string/vendor_slice_uri` defined as `""`).
2. In device-specific target builds, override the string resource in a **resource overlay** (`res/values/strings.xml`) to point to the provider's valid authority `content://...`.
3. TV Settings checks provider validity via [SliceUtils.isSliceProviderValid()](https://cs.android.com/android/platform/superproject/main/+/main:packages/apps/TvSettings/Settings/src/com/android/tv/settings/util/SliceUtils.java;l=41). If the URI is empty or the provider is missing, the preference is automatically hidden; if a valid URI overlay is provided, the preference is displayed seamlessly.

---

## 3. Extending Slice UI & Custom UX

If required UX capabilities are not yet supported directly out-of-the-box by standard slice rows, **add generic hooks in the base TV Settings code** and trigger them via slice property extras or row builders.

### 3.1 Key Combo & Keyboard Shortcut Triggers
Slice preferences can react to physical remote or keyboard button combinations (even when the preference item itself is hidden from the UI):

```java
// Example from ConnectedDevicesSliceProvider.java
Bundle properties = new Bundle();
Bundle extras = new Bundle();
// Define key combo (e.g., KEYCODE_6 followed by KEYCODE_7)
extras.putIntArray("PreferenceKeyboardShortcut", new int[]{
        KeyEvent.KEYCODE_6, KeyEvent.KEYCODE_7
});
extras.putBoolean("PreferenceKeyboardShortcutSequential", true);
properties.putBundle("extras", extras);
properties.putBoolean("isPreferenceVisible", false); // Keep hidden in UI

RowBuilder shortcutRow = new RowBuilder()
        .setKey("test_play_store_shortcut")
        .setTitle("Play Store Shortcut")
        .setProperties(properties)
        .setPendingIntent(pendingIntent);

psb.addPreference(shortcutRow);
```

### 3.2 Locked Pages & Admin Restrictions
When enterprise restrictions or device admin policies disable specific settings:
1. Check enforcement status using `RestrictedLockUtilsInternal.checkIfRestrictionEnforced()`.
2. Redirect the row action to the admin support intent (`RestrictedLockUtils.getShowAdminSupportDetailsIntent()`).

```java
// Example from ConnectedDevicesSliceProvider.java
RestrictedLockUtils.EnforcedAdmin admin = RestrictedLockUtilsInternal.checkIfRestrictionEnforced(
        getContext(), UserManager.DISALLOW_CONFIG_BLUETOOTH, UserHandle.myUserId());

Intent action;
if (admin == null) {
    action = new Intent(ACTION_CONNECT_INPUT).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
} else {
    action = RestrictedLockUtils.getShowAdminSupportDetailsIntent(getContext(), admin);
    action.putExtra(DevicePolicyManager.EXTRA_RESTRICTION, UserManager.DISALLOW_CONFIG_BLUETOOTH);
}

psb.addPreference(new RowBuilder()
        .setKey("pair_remote")
        .setTitle(getString(R.string.bluetooth_pair_accessory))
        .setAction(action));
```

---

## 4. Key References & Source Files

- **Core Slice Provider Base**: [TvSettingsSliceProvider.java](https://cs.android.com/android/platform/superproject/main/+/main:packages/apps/TvSettings/TwoPanelSettingsLib/src/com/android/tv/twopanelsettings/slices/TvSettingsSliceProvider.java)
- **Slice Preference Builder**: [PreferenceSliceBuilder.java](https://cs.android.com/android/platform/superproject/main/+/main:packages/apps/TvSettings/TwoPanelSettingsLib/src/com/android/tv/twopanelsettings/slices/builders/PreferenceSliceBuilder.java)
- **Reference OEM Slice Provider**: [ConnectedDevicesSliceProvider.java](https://cs.android.com/android/platform/superproject/main/+/main:packages/apps/TvSettings/Settings/src/com/android/tv/settings/accessories/ConnectedDevicesSliceProvider.java)
- **Updatable Settings Sample**: [MainSettingsSliceProvider.kt](https://cs.android.com/android/platform/superproject/main/+/main:packages/apps/TvSettings/TwoPanelSettingsLib/samples/updatablesettings/src/com/example/updatablesettings/MainSettingsSliceProvider.kt)
- **Slice Shard & Caching Engine**: [SliceShard.kt](https://cs.android.com/android/platform/superproject/main/+/main:packages/apps/TvSettings/TwoPanelSettingsLib/src/com/android/tv/twopanelsettings/slices/SliceShard.kt)
- **Slice Utilities**: [SliceUtils.java](https://cs.android.com/android/platform/superproject/main/+/main:packages/apps/TvSettings/Settings/src/com/android/tv/settings/util/SliceUtils.java)
