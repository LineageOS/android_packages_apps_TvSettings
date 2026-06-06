/*
 * Copyright (C) 2021 The Android Open Source Project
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

package com.android.tv.settings.library;

import android.annotation.SystemApi;
import android.content.Intent;
import android.graphics.drawable.Drawable;
import android.os.Bundle;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.IntStream;

/**
 *  Hold the data of a Settings Preference.
 */
@SystemApi
public class PreferenceCompat {
    public static final byte TYPE_PREFERENCE = 0;
    public static final byte TYPE_PREFERENCE_CATEGORY = 1;
    public static final byte TYPE_PREFERENCE_ACCESS_POINT = 2;
    public static final byte TYPE_PREFERENCE_COLLAPSE_CATEGORY = 3;
    public static final byte TYPE_LIST = 4;
    public static final byte TYPE_SWITCH = 5;
    public static final byte TYPE_RADIO = 6;
    public static final byte TYPE_DIALOG = 7;

    public static final byte STATUS_UNASSIGNED = 0;
    public static final byte STATUS_OFF = 1;
    public static final byte STATUS_ON = 2;

    private final String[] mKey;
    private String mTitle;
    private String mSummary;
    private String mContentDescription;
    private Bundle mExtras;
    private Intent mIntent;
    private Drawable mIcon;
    private CharSequence[] mEntries;
    private CharSequence[] mEntryValues;
    private int mValueIndex;
    private String mValue;
    private boolean mHasSlice;
    private String mSliceUri;
    private String mMessage;
    private String mNeutralButtonText;
    private String mNegativeButtonText;
    private String mPositiveButtonText;

    // 0 : preference, 1 : preferenceCategory, 2 : AccessPointPreference
    private byte mType;

    // 0 : not updated, 1 : unchecked, 2 : checked
    private byte mChecked;

    // 0 : not updated, 1 : invisible, 2: visible
    private byte mVisible;

    // 0: not updated, 1 :not selectable, 2: selectable
    private byte mSelectable;

    // 0: not updated, 1 :not selectable, 2: selectable
    private byte mEnabled;

    // 0: not updated, 1 :not focused, 2: focused
    private boolean mIsFocused;

    private boolean mShouldRemove;

    // Indicate whether there is on preference change listener
    private boolean mHasOnPreferenceChangeListener;

    // Indicates whether the preference is a restricted preference.
    private boolean mIsRestricted;

    // Indicates whether the preference is disabled by admin.
    private boolean mIsDisabledByAdmin;

    private byte mPersistent;

    private String mRadioGroup;

    // Next state of the current state, -1 to indicate there is no next state.
    private Integer mNextState;

    private List<PreferenceCompat> mChildPrefCompats;

    @SystemApi
    public void setChildPrefCompats(
            List<PreferenceCompat> childPrefCompats) {
        this.mChildPrefCompats = childPrefCompats;
    }

    @SystemApi
    public List<PreferenceCompat> getChildPrefCompats() {
        if (mChildPrefCompats == null) {
            mChildPrefCompats = new ArrayList<>();
        }
        return mChildPrefCompats;
    }

    @SystemApi
    public int getChildPrefsCount() {
        return mChildPrefCompats == null ? 0 : mChildPrefCompats.size();
    }

    @SystemApi
    public void clearChildPrefCompats() {
        mChildPrefCompats = new ArrayList<>();
    }

    @SystemApi
    public PreferenceCompat findChildPreferenceCompat(String[] prefKey) {
        if (prefKey == null || prefKey.length != this.mKey.length + 1) {
            return null;
        }
        if (IntStream.range(0, mKey.length).anyMatch(i -> !(mKey[i].equals(prefKey[i])))) {
            return null;
        }
        if (mChildPrefCompats != null) {
            return mChildPrefCompats.stream()
                    .filter(preferenceParcelable ->
                            preferenceParcelable.getKey()[preferenceParcelable.getKey().length - 1]
                                    .equals(prefKey[prefKey.length - 1]))
                    .findFirst()
                    .orElse(null);
        }
        return null;
    }

    @SystemApi
    public PreferenceCompat(String key) {
        this.mKey = new String[]{key};
    }

    @SystemApi
    public PreferenceCompat(String[] key) {
        this.mKey = key;
    }

    @SystemApi
    public PreferenceCompat(String[] key, String title) {
        this.mKey = key;
        this.mTitle = title;
    }

    @SystemApi
    public PreferenceCompat(String[] key, String title, String summary) {
        this(key, title);
        this.mSummary = summary;
    }

    @SystemApi
    public String[] getKey() {
        return mKey;
    }

    @SystemApi
    public String getTitle() {
        return mTitle;
    }

    @SystemApi
    public void setTitle(String title) {
        this.mTitle = title;
    }

    @SystemApi
    public String getSummary() {
        return mSummary;
    }

    @SystemApi
    public void setSummary(String summary) {
        this.mSummary = summary;
    }

    @SystemApi
    public Drawable getIcon() {
        return mIcon;
    }

    @SystemApi
    public void setIcon(Drawable icon) {
        this.mIcon = icon;
    }

    @SystemApi
    public String getContentDescription() {
        return mContentDescription;
    }

    @SystemApi
    public String getMessage() {
        return mMessage;
    }

    @SystemApi
    public void setMessage(String message) {
        this.mMessage = message;
    }

    @SystemApi
    public String getNeutralButtonText() {
        return mNeutralButtonText;
    }

    @SystemApi
    public void setNeutralButtonText(String neutralButtonText) {
        this.mNeutralButtonText = neutralButtonText;
    }

    @SystemApi
    public String getNegativeButtonText() {
        return mNegativeButtonText;
    }

    @SystemApi
    public void setNegativeButtonText(String negativeButtonText) {
        this.mNegativeButtonText = negativeButtonText;
    }

    @SystemApi
    public String getPositiveButtonText() {
        return mPositiveButtonText;
    }

    @SystemApi
    public void setPositiveButtonText(String positiveButtonText) {
        this.mPositiveButtonText = positiveButtonText;
    }

    @SystemApi
    public int getType() {
        return mType;
    }

    @SystemApi
    public void setType(byte type) {
        this.mType = type;
    }

    @SystemApi
    public CharSequence[] getEntries() {
        return mEntries;
    }

    @SystemApi
    public void setEntries(CharSequence[] entries) {
        mEntries = entries;
    }

    @SystemApi
    public CharSequence[] getEntryValues() {
        return mEntryValues;
    }

    @SystemApi
    public void setEntryValues(CharSequence[] entryValues) {
        mEntryValues = entryValues;
    }

    @SystemApi
    public int getValueIndex() {
        return mValueIndex;
    }

    @SystemApi
    public void setValueIndex(int valueIndex) {
        mValueIndex = valueIndex;
    }

    @SystemApi
    public String getValue() {
        return mValue;
    }

    @SystemApi
    public void setValue(String value) {
        mValue = value;
    }

    @SystemApi
    public boolean hasSlice() {
        return mHasSlice;
    }

    @SystemApi
    public void setHasSlice(boolean hasSlice) {
        mHasSlice = hasSlice;
    }

    @SystemApi
    public String getSliceUri() {
        return mSliceUri;
    }

    @SystemApi
    public void setSliceUri(String sliceUri) {
        mSliceUri = sliceUri;
    }

    @SystemApi
    public boolean shouldRemove() {
        return mShouldRemove;
    }

    @SystemApi
    public void setShouldRemove(boolean shouldRemove) {
        mShouldRemove = shouldRemove;
    }

    @SystemApi
    public boolean hasOnPreferenceChangeListener() {
        return mHasOnPreferenceChangeListener;
    }

    @SystemApi
    public void setHasOnPreferenceChangeListener(boolean hasOnPreferenceChangeListener) {
        mHasOnPreferenceChangeListener = hasOnPreferenceChangeListener;
    }

    @SystemApi
    public Integer getNextState() {
        return mNextState;
    }

    @SystemApi
    public void setNextState(Integer nextState) {
        mNextState = nextState;
    }

    @SystemApi
    public void setContentDescription(String contentDescription) {
        this.mContentDescription = contentDescription;
    }

    @SystemApi
    public byte getChecked() {
        return mChecked;
    }

    @SystemApi
    public void setChecked(byte checked) {
        this.mChecked = checked;
    }

    @SystemApi
    public void setChecked(boolean checked) {
        setChecked(ManagerUtil.getChecked(checked));
    }

    @SystemApi
    public void setVisible(boolean visible) {
        setVisible(ManagerUtil.getVisible(visible));
    }

    @SystemApi
    public byte getVisible() {
        return mVisible;
    }

    @SystemApi
    public void setVisible(byte visible) {
        this.mVisible = visible;
    }

    @SystemApi
    public byte getSelectable() {
        return mSelectable;
    }

    @SystemApi
    public void setSelectable(byte selectable) {
        this.mSelectable = selectable;
    }

    @SystemApi
    public void setSelectable(boolean selectable) {
        this.mSelectable = ManagerUtil.getSelectable(selectable);
    }

    @SystemApi
    public byte getEnabled() {
        return mEnabled;
    }

    @SystemApi
    public void setEnabled(byte enabled) {
        this.mEnabled = enabled;
    }

    @SystemApi
    public boolean isRestricted() {
        return mIsRestricted;
    }

    @SystemApi
    public void setRestricted(boolean restricted) {
        mIsRestricted = restricted;
    }

    @SystemApi
    public boolean isDisabledByAdmin() {
        return mIsDisabledByAdmin;
    }

    @SystemApi
    public void setDisabledByAdmin(boolean disabledByAdmin) {
        mIsDisabledByAdmin = disabledByAdmin;
    }

    @SystemApi
    public byte getPersistent() {
        return mPersistent;
    }

    @SystemApi
    public void setPersistent(byte persistent) {
        mPersistent = persistent;
    }

    @SystemApi
    public void setPersistent(boolean persistent) {
        setPersistent(ManagerUtil.getPersistent(persistent));
    }

    @SystemApi
    public String getRadioGroup() {
        return mRadioGroup;
    }

    @SystemApi
    public void setRadioGroup(String radioGroup) {
        mRadioGroup = radioGroup;
    }

    @SystemApi
    public void setEnabled(boolean enabled) {
        setEnabled(ManagerUtil.getEnabled(enabled));
    }

    @SystemApi
    public boolean isFocused() {
        return mIsFocused;
    }

    @SystemApi
    public void setFocused(boolean focused) {
        mIsFocused = focused;
    }

    @SystemApi
    public Bundle getExtras() {
        return mExtras;
    }

    @SystemApi
    public void setExtras(Bundle extras) {
        this.mExtras = extras;
    }

    @SystemApi
    public void addInfo(String key, Object value) {
        if (mExtras == null) {
            mExtras = new Bundle();
        }
        mExtras.putObject(key, value);
    }

    @SystemApi
    public Object getInfo(String key) {
        if (mExtras != null) {
            return mExtras.get(key);
        }
        return null;
    }

    @SystemApi
    public void getInfo(String key, int value) {
        if (mExtras == null) {
            mExtras = new Bundle();
        }
        mExtras.putInt(key, value);
    }

    @SystemApi
    public Intent getIntent() {
        return mIntent;
    }

    @SystemApi
    public void setIntent(Intent intent) {
        this.mIntent = intent;
    }

    @SystemApi
    public void initChildPreferences() {
        mChildPrefCompats = new ArrayList<>();
    }

    @SystemApi
    public void addChildPrefCompat(PreferenceCompat childPrefCompat) {
        if (mChildPrefCompats == null) {
            mChildPrefCompats = new ArrayList<>();
        }
        mChildPrefCompats.add(childPrefCompat);
    }

    @Override
    public String toString() {
        return "PreferenceCompat{"
                + "mKey=" + Arrays.toString(mKey)
                + ", mTitle='" + mTitle + '\''
                + ", mSummary='" + mSummary + '\''
                + ", mContentDescription='" + mContentDescription
                + '\'' + ", mExtras=" + mExtras
                + ", mIntent=" + mIntent
                + ", mIcon=" + mIcon
                + ", mValue='" + mValue + '\''
                + ", mType=" + mType
                + ", mChecked=" + mChecked
                + ", mVisible=" + mVisible
                + ", mSelectable=" + mSelectable
                + ", mEnabled=" + mEnabled
                + ", mShouldRemove=" + mShouldRemove
                + ", mHasOnPreferenceChangeListener=" + mHasOnPreferenceChangeListener
                + ", mNextState=" + mNextState
                + ", mChildPrefCompats=" + mChildPrefCompats
                + '}';
    }
}
