/*
 * Copyright (C) 2026 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.android.tv.settings.inputmethod;

import android.annotation.NonNull;
import android.annotation.Nullable;
import android.content.Context;
import android.hardware.input.InputDeviceIdentifier;
import android.hardware.input.InputManager;
import android.hardware.input.KeyboardLayout;
import android.hardware.input.KeyboardLayoutSelectionResult;
import android.os.Bundle;
import android.os.UserHandle;
import android.text.TextUtils;
import android.view.inputmethod.InputMethodInfo;
import android.view.inputmethod.InputMethodManager;
import android.view.inputmethod.InputMethodSubtype;

import androidx.annotation.Keep;
import androidx.preference.Preference;
import androidx.preference.PreferenceCategory;
import androidx.preference.PreferenceScreen;

import com.android.tv.settings.R;
import com.android.tv.settings.SettingsPreferenceFragment;
import com.android.tv.twopanelsettings.TwoPanelSettingsFragment;
import com.android.tv.twopanelsettings.slices.SliceShard;

import java.util.List;
import java.util.Objects;

/**
 * Fragment that lists enabled IMEs and their subtypes, allowing the user to configure a specific
 * physical keyboard layout for each language they have selected.
 */
@Keep
public class PhysicalKeyboardImeListFragment extends SettingsPreferenceFragment
        implements InputManager.InputDeviceListener {
    private static final String ARG_DEVICE_NAME = "deviceName";
    private static final String ARG_DEVICE_ID = "deviceId";
    private static final String ARG_INPUT_DEVICE_IDENTIFIER = "inputDeviceIdentifier";

    private InputDeviceIdentifier mInputDeviceIdentifier;
    private int mDeviceId;
    private String mDeviceName;
    private InputManager mInputManager;
    private List<InputMethodInfo> mEnabledInputMethods;

    /** Prepares the args with the provided parameters. */
    public static void prepareArgs(
            @NonNull Bundle args,
            @NonNull InputDeviceIdentifier inputDeviceIdentifier,
            @NonNull String deviceName,
            int deviceId) {
        args.putParcelable(ARG_INPUT_DEVICE_IDENTIFIER, inputDeviceIdentifier);
        args.putString(ARG_DEVICE_NAME, deviceName);
        args.putInt(ARG_DEVICE_ID, deviceId);
    }

    @Override
    public void onCreatePreferences(Bundle bundle, String s) {
        final Context themedContext = getPreferenceManager().getContext();
        Bundle args = requireArguments();
        mInputDeviceIdentifier =
                args.getParcelable(ARG_INPUT_DEVICE_IDENTIFIER, InputDeviceIdentifier.class);

        mDeviceName = args.getString(ARG_DEVICE_NAME);
        mDeviceId = args.getInt(ARG_DEVICE_ID);

        final PreferenceScreen screen =
                getPreferenceManager().createPreferenceScreen(themedContext);
        screen.setTitle(themedContext.getString(R.string.physical_keyboard_title));
        screen.setSummary(mDeviceName);
        mInputManager = Objects.requireNonNull(themedContext.getSystemService(InputManager.class));

        InputMethodManager imm =
                Objects.requireNonNull(themedContext.getSystemService(InputMethodManager.class));
        mEnabledInputMethods =
                InputMethodHelper.getEnabledSystemInputMethodList(themedContext);

        for (InputMethodInfo imi : mEnabledInputMethods) {
            List<InputMethodSubtype> userEnabledSubtypes =
                    imm.getEnabledInputMethodSubtypeList(
                            imi,
                            /* allowsImplicitlyEnabledSubtypes= */ false);
            PreferenceCategory category = new PreferenceCategory(themedContext);
            category.setTitle(
                    themedContext.getString(
                            R.string.keyboard_ime_category_title,
                            imi.loadLabel(themedContext.getPackageManager())));
            category.setKey(imi.getId() + "_category");
            screen.addPreference(category);
            if (userEnabledSubtypes.isEmpty()) {
                category.addPreference(createImePreference(themedContext, imi, null));
            } else {
                for (InputMethodSubtype subtype : userEnabledSubtypes) {
                    category.addPreference(createImePreference(themedContext, imi, subtype));
                }
            }
        }
        setPreferenceScreen(screen);
    }

    @Override
    public void onResume() {
        super.onResume();
        // If the physical keyboard was disconnected from {@link KeyboardLayoutSelectionFragment}
        if (mInputManager.getInputDevice(mDeviceId) == null) {
            back();
        } else {
            // Updates summaries to properly reflect any physical keyboard layout changes made by
            // the user
            updateSummaries();
        }
        mInputManager.registerInputDeviceListener(this, null);
    }

    @Override
    public void onPause() {
        super.onPause();
        mInputManager.unregisterInputDeviceListener(this);
    }

    @Override
    protected int getPageId() {
        return super.getPageId();
    }

    @Override
    public void onInputDeviceAdded(int deviceId) {
        // ignore
    }

    @Override
    public void onInputDeviceRemoved(int deviceId) {
        if (deviceId == mDeviceId) {
            back();
        }
    }

    @Override
    public void onInputDeviceChanged(int deviceId) {
        // ignore
    }

    private void setupNavigation(Preference pref, InputMethodInfo imi, InputMethodSubtype subtype) {
        KeyboardLayoutSelectionFragment.prepareArgs(
                pref.getExtras(),
                mInputDeviceIdentifier,
                mDeviceName,
                mDeviceId,
                null,
                imi,
                subtype);
        pref.setFragment(KeyboardLayoutSelectionFragment.class.getName());
    }

    private Preference createImePreference(
            Context context, InputMethodInfo imi, @Nullable InputMethodSubtype subtype) {
        Preference pref = new Preference(context);
        pref.setKey(getPreferenceKey(imi, subtype));

        CharSequence title;
        if (subtype == null) {
            title = imi.loadLabel(context.getPackageManager());
        } else {
            title =
                    subtype.getDisplayName(
                            context,
                            imi.getPackageName(),
                            imi.getServiceInfo().applicationInfo);
            if (TextUtils.isEmpty(title)) {
                title = imi.loadLabel(context.getPackageManager());
            }
        }

        pref.setTitle(title);
        pref.setSummary(getLayoutLabel(imi, subtype, context));
        setupNavigation(pref, imi, subtype);
        return pref;
    }

    private void back() {
        if (getCallbackFragment() instanceof TwoPanelSettingsFragment parentFragment) {
            if (parentFragment.isFragmentInTheMainPanel(this)) {
                parentFragment.navigateBack();
            }
        } else if (getCallbackFragment()
                instanceof SliceShard.OnePanelSliceFragmentContainer container) {
            container.navigateBack();
        }
    }

    /**
     * Fetches the label of the currently selected physical keyboard layout for a given IME
     * language. If no specific layout match is found, this falls back to the system default
     * physical keyboard layout of English (US) QWERTY.
     */
    private CharSequence getLayoutLabel(
            InputMethodInfo imi, InputMethodSubtype subtype, Context context) {
        int userId = UserHandle.myUserId();

        KeyboardLayoutSelectionResult result =
                mInputManager.getKeyboardLayoutForInputDevice(
                        mInputDeviceIdentifier, userId, imi, subtype);

        if (result.getLayoutDescriptor() != null) {
            KeyboardLayout layout = mInputManager.getKeyboardLayout(result.getLayoutDescriptor());
            if (layout != null) {
                if (result.getSelectionCriteria()
                        == KeyboardLayoutSelectionResult.LAYOUT_SELECTION_CRITERIA_USER) {
                    return context.getString(
                            R.string.keyboard_layout_user_selected, layout.getLabel());
                } else {
                    return context.getString(R.string.keyboard_layout_automatic, layout.getLabel());
                }
            }
        }

        return context.getString(
                R.string.keyboard_layout_automatic,
                context.getString(R.string.default_keyboard_layout));
    }

    /** Generates a unique preference key for a given IME and subtype combination. */
    private String getPreferenceKey(InputMethodInfo imi, @Nullable InputMethodSubtype subtype) {
        if (subtype == null) {
            return imi.getId();
        }
        return imi.getId() + "_" + subtype.hashCode();
    }

    /**
     * Refreshes the summary text of all preferences to reflect any layout changes the user may have
     * made in the selection fragment.
     */
    private void updateSummaries() {
        Context context = requireContext();
        InputMethodManager imm =
                Objects.requireNonNull(context.getSystemService(InputMethodManager.class));

        for (InputMethodInfo imi : mEnabledInputMethods) {
            List<InputMethodSubtype> userEnabledSubtypes =
                    imm.getEnabledInputMethodSubtypeList(
                            imi,
                            /* allowsImplicitlyEnabledSubtypes= */ false);

            if (userEnabledSubtypes.isEmpty()) {
                updatePreferenceSummary(imi, null, context);
            } else {
                for (InputMethodSubtype subtype : userEnabledSubtypes) {
                    updatePreferenceSummary(imi, subtype, context);
                }
            }
        }
    }

    private void updatePreferenceSummary(
            InputMethodInfo imi, @Nullable InputMethodSubtype subtype, Context context) {
        Preference pref = findPreference(getPreferenceKey(imi, subtype));
        if (pref != null) {
            pref.setSummary(getLayoutLabel(imi, subtype, context));
        }
    }
}
