/*
 * Copyright (C) 2022 The Android Open Source Project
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
import android.hardware.input.InputManagerGlobal;
import android.hardware.input.KeyboardLayout;
import android.hardware.input.KeyboardLayoutSelectionResult;
import android.os.Bundle;
import android.os.UserHandle;
import android.text.TextUtils;
import android.view.inputmethod.InputMethodInfo;
import android.view.inputmethod.InputMethodManager;
import android.view.inputmethod.InputMethodSubtype;

import androidx.preference.Preference;
import androidx.preference.PreferenceScreen;

import com.android.tv.settings.Flags;
import com.android.tv.settings.R;
import com.android.tv.settings.RadioPreference;
import com.android.tv.settings.SettingsPreferenceFragment;
import com.android.tv.twopanelsettings.TwoPanelSettingsFragment;
import com.android.tv.twopanelsettings.slices.SliceShard;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

/**
 * Presents the user a list of all available keyboard layouts / languages and switches to
 * the selected layout.
 */
public class KeyboardLayoutSelectionFragment extends SettingsPreferenceFragment
        implements InputManager.InputDeviceListener {
    private static final String LAYOUT_RADIO_GROUP = "layout";
    private static final String ARG_DEVICE_NAME = "deviceName";
    private static final String ARG_LAYOUT_IDENTIFIER = "layoutIdentifier";
    private static final String ARG_DEVICE_ID = "deviceId";
    private static final String ARG_INPUT_DEVICE_IDENTIFIER = "inputDeviceIdentifier";
    private static final String ARG_IMI = "imi";
    private static final String ARG_SUBTYPE = "subtype";

    private InputDeviceIdentifier mInputDeviceIdentifier;
    private InputMethodInfo mInputMethodInfo;
    private InputMethodSubtype mSubtype;
    private int mDeviceId;
    private InputManager mInputManager;

    /**
     * Prepares the args with the provided parameters.
     */
    public static void prepareArgs(@NonNull Bundle args,
            @NonNull InputDeviceIdentifier inputDeviceIdentifier,
            @NonNull String deviceName, int deviceId, @Nullable String currentLayoutIdentifier) {
        prepareArgs(
                args,
                inputDeviceIdentifier,
                deviceName,
                deviceId,
                currentLayoutIdentifier,
                /* imi= */ null,
                /* subtype= */ null);
    }

    /**
     * Prepares the args with the provided parameters.
     */
    public static void prepareArgs(
            @NonNull Bundle args,
            @NonNull InputDeviceIdentifier inputDeviceIdentifier,
            @NonNull String deviceName,
            int deviceId,
            @Nullable String currentLayoutIdentifier,
            @Nullable InputMethodInfo imi,
            @Nullable InputMethodSubtype subtype) {
        args.putParcelable(ARG_INPUT_DEVICE_IDENTIFIER, inputDeviceIdentifier);
        args.putString(ARG_DEVICE_NAME, deviceName);
        args.putInt(ARG_DEVICE_ID, deviceId);
        if (currentLayoutIdentifier != null) {
            args.putString(ARG_LAYOUT_IDENTIFIER, currentLayoutIdentifier);
        }
        if (imi != null) {
            args.putParcelable(ARG_IMI, imi);
        }
        if (subtype != null) {
            args.putParcelable(ARG_SUBTYPE, subtype);
        }
    }

    @Override
    public void onCreatePreferences(Bundle bundle, String s) {
        final Context themedContext = getPreferenceManager().getContext();
        Bundle args = requireArguments();
        mInputDeviceIdentifier =
                args.getParcelable(ARG_INPUT_DEVICE_IDENTIFIER, InputDeviceIdentifier.class);
        String deviceName = args.getString(ARG_DEVICE_NAME);
        mDeviceId = args.getInt(ARG_DEVICE_ID);
        String currentLayoutIdentifier = args.getString(ARG_LAYOUT_IDENTIFIER);

        mInputManager = Objects.requireNonNull(themedContext.getSystemService(InputManager.class));

        KeyboardLayout[] keyboardLayouts;
        if (Flags.enablePhysicalKeyboardLayoutsPerImeSubtype()) {
            mInputMethodInfo =
                    Objects.requireNonNull(args.getParcelable(ARG_IMI, InputMethodInfo.class));
            mSubtype = args.getParcelable(ARG_SUBTYPE, InputMethodSubtype.class);
            int userId = UserHandle.myUserId();

            if (currentLayoutIdentifier == null) {
                KeyboardLayoutSelectionResult result =
                        mInputManager.getKeyboardLayoutForInputDevice(
                                mInputDeviceIdentifier, userId, mInputMethodInfo, mSubtype);
                currentLayoutIdentifier = result.getLayoutDescriptor();
            }

            keyboardLayouts =
                    mInputManager.getKeyboardLayoutListForInputDevice(
                            mInputDeviceIdentifier, userId, mInputMethodInfo, mSubtype);
            if (keyboardLayouts.length == 0) {
                keyboardLayouts = mInputManager.getKeyboardLayouts();
            }
        } else {
            keyboardLayouts = mInputManager.getKeyboardLayouts();
        }

        final PreferenceScreen screen =
                getPreferenceManager().createPreferenceScreen(themedContext);
        screen.setTitle(themedContext.getString(R.string.keyboard_layout_dialog_title));
        screen.setSummary(deviceName);

        populateLayoutPreferences(themedContext, screen, keyboardLayouts, currentLayoutIdentifier);

        setPreferenceScreen(screen);
    }

    private void populateLayoutPreferences(
            Context context,
            PreferenceScreen screen,
            KeyboardLayout[] keyboardLayouts,
            String currentLayoutIdentifier) {
        Arrays.sort(keyboardLayouts);
        RadioPreference activePreference = null;
        for (KeyboardLayout kl : keyboardLayouts) {
            final RadioPreference radioPreference = new RadioPreference(context);
            radioPreference.setKey(kl.getDescriptor());
            radioPreference.setPersistent(false);
            radioPreference.setTitle(kl.getLabel());
            radioPreference.setRadioGroup(LAYOUT_RADIO_GROUP);
            radioPreference.setLayoutResource(
                    com.android.tv.settings.R.layout.preference_reversed_widget);
            if (Flags.enablePhysicalKeyboardLayoutsPerImeSubtype()) {
                radioPreference.setFragment(KeyboardLayoutPreviewFragment.class.getName());
                radioPreference.getExtras().putString(
                        KeyboardLayoutPreviewFragment.EXTRA_LAYOUT_DESCRIPTOR, kl.getDescriptor());
            }
            if (TextUtils.equals(kl.getDescriptor(), currentLayoutIdentifier)) {
                radioPreference.setChecked(true);
                activePreference = radioPreference;
            }
            screen.addPreference(radioPreference);
        }

        if (activePreference != null) {
            scrollToPreference(activePreference);
        }
    }

    @Override
    public boolean onPreferenceTreeClick(Preference preference) {
        if (preference instanceof RadioPreference radioPreference) {
            radioPreference.clearOtherRadioPreferences(getPreferenceScreen());
            if (radioPreference.isChecked()) {
                String layoutDescriptor = radioPreference.getKey();
                if (Flags.enablePhysicalKeyboardLayoutsPerImeSubtype()) {
                    setKeyboardLayoutForSubtypes(layoutDescriptor);
                } else {
                    InputManagerGlobal.getInstance()
                            .setKeyboardLayoutOverrideForInputDevice(
                                    mInputDeviceIdentifier, layoutDescriptor);
                    // Specific subtype layouts take precedence over global overrides.
                    // Update them to match so this global selection takes effect
                    // regardless of the selected subtype.
                    setLayoutForEnabledImesAndSubtypes(layoutDescriptor);
                }
            } else {
                radioPreference.setChecked(true);
            }
        }
        return super.onPreferenceTreeClick(preference);
    }

    /**
     * Configures the physical keyboard layout for the selected IME.
     *
     * Updates only the selected subtype if one is provided. Otherwise, updates all
     * implicitly enabled subtypes the IME may fall back to when subtype context is missing.
     * For example, this can happen when the flag is enabled but an IME is not reporting
     * subtypes, in which case it has an implicitly enabled subtype such as English (US).
     */
    private void setKeyboardLayoutForSubtypes(String layoutDescriptor) {
        final int userId = UserHandle.myUserId();
        if (mSubtype != null) {
            mInputManager.setKeyboardLayoutForInputDevice(
                    mInputDeviceIdentifier,
                    userId,
                    mInputMethodInfo,
                    mSubtype,
                    layoutDescriptor);
            return;
        }

        InputMethodManager imm =
                Objects.requireNonNull(requireContext().getSystemService(InputMethodManager.class));
        List<InputMethodSubtype> subtypesToUpdate = new ArrayList<>(
                imm.getEnabledInputMethodSubtypeList(
                        mInputMethodInfo,
                        /* allowsImplicitlyEnabledSubtypes= */ true));

        // Updates null subtype to ensure PhysicalKeyboardImeListFragment#updateSummaries()
        // always reflects the currently selected layout.
        subtypesToUpdate.add(null);

        for (InputMethodSubtype subtype : subtypesToUpdate) {
            mInputManager.setKeyboardLayoutForInputDevice(
                    mInputDeviceIdentifier,
                    userId,
                    mInputMethodInfo,
                    subtype,
                    layoutDescriptor);
        }
    }

    /**
     * Applies the provided layout to all enabled IMEs and their enabled subtypes.
     *
     * <p>This serves as a cleanup mechanism when
     * {@link Flags#enablePhysicalKeyboardLayoutsPerImeSubtype()} is disabled, ensuring that any
     * previously configured per-subtype layouts are explicitly overwritten to match the target
     * layout.
     */
    private void setLayoutForEnabledImesAndSubtypes(String layoutDescriptor) {
        final int userId = UserHandle.myUserId();
        InputMethodManager imm =
                Objects.requireNonNull(requireContext().getSystemService(InputMethodManager.class));

        for (InputMethodInfo imi : imm.getEnabledInputMethodList()) {
            List<InputMethodSubtype> subtypesToUpdate = new ArrayList<>(
                    imm.getEnabledInputMethodSubtypeList(
                        imi,
                        /* allowsImplicitlyEnabledSubtypes= */ true));

            subtypesToUpdate.add(null);

            for (InputMethodSubtype subtype : subtypesToUpdate) {
                mInputManager.setKeyboardLayoutForInputDevice(
                        mInputDeviceIdentifier,
                        userId,
                        imi,
                        subtype,
                        layoutDescriptor);
            }
        }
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

    @Override
    public void onResume() {
        super.onResume();
        mInputManager.registerInputDeviceListener(this, null);
    }

    @Override
    public void onPause() {
        super.onPause();
        mInputManager.unregisterInputDeviceListener(this);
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
}
