/*
 * Copyright (C) 2019 The Android Open Source Project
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
package com.android.tv.twopanelsettings.slices;

import android.content.Context;
import android.content.res.TypedArray;
import android.text.TextUtils;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.annotation.VisibleForTesting;
import androidx.preference.Preference;
import androidx.preference.PreferenceViewHolder;

import com.android.tv.twopanelsettings.R;
import com.android.tv.twopanelsettings.slices.compat.core.SliceActionImpl;

/**
 * A preference that represents a slice provided by another app.
 */
public class SlicePreference extends Preference implements HasSliceAction, HasSliceUri,
        HasCustomContentDescription {

    private static final String TAG = "SlicePreference";
    private static final String SEPARATOR = ",";

    private String mUri;
    private int mActionId;
    private SliceActionImpl mAction;
    private SliceActionImpl mFollowUpAction;
    private String mContentDescription;

    public EmbeddedSlicePreferenceHelper mHelper;

    public SlicePreference(Context context) {
        super(context);
        init(null);
    }

    public SlicePreference(Context context, AttributeSet attrs) {
        super(context, attrs);
        init(attrs);
    }

    @Override
    public void onBindViewHolder(PreferenceViewHolder holder) {
        super.onBindViewHolder(holder);
        if (!TextUtils.isEmpty(mContentDescription)) {
            holder.itemView.setContentDescription(mContentDescription);
        }
    }

    protected void init(@Nullable AttributeSet attrs) {
        if (attrs != null) {
            initStyleAttributes(attrs);
        }
        if (isEmbedded() && mUri != null) {
            mHelper = new EmbeddedSlicePreferenceHelper(this, mUri);
        }
    }

    private void initStyleAttributes(AttributeSet attrs) {
        final TypedArray a = getContext().obtainStyledAttributes(
                attrs, R.styleable.SlicePreference);
        for (int i = a.getIndexCount() - 1; i >= 0; i--) {
            int attr = a.getIndex(i);
            if (attr == R.styleable.SlicePreference_uri) {
                mUri = a.getString(attr);
                break;
            }
        }
    }

    protected boolean isEmbedded() {
        if (TextUtils.isEmpty(mUri)) {
            return false;
        }
        try {
            return android.net.Uri.parse(mUri).getBooleanQueryParameter(
                    "is_embedded_slice_preference", false);
        } catch (Exception e) {
            return false;
        }
    }

    @Override
    public void onAttached() {
        super.onAttached();
        if (mHelper != null) {
            mHelper.onAttached();
        }
    }

    @Override
    public void onDetached() {
        super.onDetached();
        if (mHelper != null) {
            mHelper.onDetached();
        }
    }

    public void addListener(EmbeddedSlicePreferenceHelper.SlicePreferenceListener listener) {
        if (mHelper != null) {
            mHelper.setMListener(listener);
        }
    }

    public void removeListener(EmbeddedSlicePreferenceHelper.SlicePreferenceListener listener) {
        if (mHelper != null) {
            mHelper.setMListener(null);
        }
    }

    public void update() {
        if (mHelper == null || mHelper.getMNewPref() == null) {
            return;
        }
        Preference newPref = mHelper.getMNewPref();
        setEnabled(newPref.isEnabled());
        setTitle(newPref.getTitle());
        setSummary(newPref.getSummary());
        setIcon(newPref.getIcon());
        getExtras().putAll(newPref.getExtras());
        if (newPref instanceof HasSliceAction
                && ((HasSliceAction) newPref).getSliceAction() != null) {
            setSliceAction(((HasSliceAction) newPref).getSliceAction());
        }
    }

    public void setUri(String uri) {
        if (!TextUtils.equals(uri, mUri)) {
            mUri = uri;
            if (mHelper != null) {
                mHelper.onDetached();
            }
            if (isEmbedded() && uri != null) {
                mHelper = new EmbeddedSlicePreferenceHelper(this, uri);
            } else {
                mHelper = null;
            }
        }
    }

    public String getUri() {
        if (mHelper != null) {
            String redirectUri = mHelper.getRedirectUri();
            if (redirectUri != null) {
                return redirectUri;
            }
            if (mHelper.getMNewPref() instanceof HasSliceUri) {
                return ((HasSliceUri) mHelper.getMNewPref()).getUri();
            }
        }
        if (!TextUtils.isEmpty(mUri)) {
            return mUri;
        }
        return null;
    }

    public EmbeddedSlicePreferenceHelper getMHelper() {
        return mHelper;
    }

    public void setMHelper(EmbeddedSlicePreferenceHelper helper) {
        this.mHelper = helper;
    }

    @Override
    public int getActionId() {
        return mActionId;
    }

    @Override
    public void setActionId(int actionId) {
        mActionId = actionId;
    }

    public void setSliceAction(SliceActionImpl action) {
        mAction = action;
    }

    @Override
    public SliceActionImpl getFollowupSliceAction() {
        return mFollowUpAction;
    }

    @Override
    public void setFollowupSliceAction(SliceActionImpl sliceAction) {
        mFollowUpAction = sliceAction;
    }

    @Override
    public SliceActionImpl getSliceAction() {
        return mAction;
    }

    /**
     * Sets the accessibility content description that will be read to the TalkBack users when they
     * select this preference.
     */
    public void setContentDescription(String contentDescription) {
        this.mContentDescription = contentDescription;
    }

    public String getContentDescription() {
        return mContentDescription;
    }
}
