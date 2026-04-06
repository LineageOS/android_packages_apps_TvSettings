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

package com.android.tv.settings.connectivity.setup;

import android.content.Context;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.leanback.widget.GuidanceStylist;
import androidx.leanback.widget.GuidedAction;
import androidx.leanback.widget.GuidedActionsStylist;
import androidx.lifecycle.ViewModelProviders;

import com.android.tv.settings.R;
import com.android.tv.settings.connectivity.security.WifiSecurityHelper;
import com.android.tv.settings.connectivity.util.GuidedActionsAlignUtil;
import com.android.tv.settings.connectivity.util.State;
import com.android.tv.settings.connectivity.util.StateMachine;

import java.util.List;

/** State responsible for entering identity (username) for Enterprise Wi-Fi. */
public class EnterIdentityState implements State {
    private final FragmentActivity mActivity;
    private Fragment mFragment;
    private UserChoiceInfo mUserChoiceInfo;
    private StateMachine mStateMachine;

    public EnterIdentityState(FragmentActivity activity) {
        mActivity = activity;
        mUserChoiceInfo = ViewModelProviders.of(mActivity).get(UserChoiceInfo.class);
        mStateMachine = ViewModelProviders.of(mActivity).get(StateMachine.class);
    }

    @Override
    public void processForward() {
        if (!mUserChoiceInfo.isVisible(UserChoiceInfo.IDENTITY)) {
            mStateMachine.getListener().onComplete(this, StateMachine.CONTINUE);
            return;
        }
        mFragment = new EnterIdentityFragment();
        FragmentChangeListener listener = (FragmentChangeListener) mActivity;
        if (listener != null) {
            listener.onFragmentChange(mFragment, true);
        }
    }

    @Override
    public void processBackward() {
        if (!mUserChoiceInfo.isVisible(UserChoiceInfo.IDENTITY)) {
            mStateMachine.getListener().onComplete(this, StateMachine.CANCEL);
            return;
        }
        mFragment = new EnterIdentityFragment();
        FragmentChangeListener listener = (FragmentChangeListener) mActivity;
        if (listener != null) {
            listener.onFragmentChange(mFragment, false);
        }
    }

    @Override
    public Fragment getFragment() {
        return mFragment;
    }

    /** Fragment that needs user to enter identity of the network. */
    public static class EnterIdentityFragment extends WifiConnectivityGuidedStepFragment {
        private UserChoiceInfo mUserChoiceInfo;
        private StateMachine mStateMachine;
        private GuidedAction mAction;

        @NonNull
        @Override
        public GuidanceStylist.Guidance onCreateGuidance(Bundle savedInstanceState) {
            String title =
                    getString(
                            R.string.title_wifi_identity,
                            WifiSecurityHelper.getSsid(getActivity()));
            // Add a newline with a space so the title has two lines, which pushes its top up to
            // align perfectly
            // with the text entry field which is statically aligned by the grid view.
            title = title + "\n ";
            return new GuidanceStylist.Guidance(title, null, null, null);
        }

        @Override
        public void onCreate(Bundle savedInstanceState) {
            mUserChoiceInfo = ViewModelProviders.of(getActivity()).get(UserChoiceInfo.class);
            mStateMachine = ViewModelProviders.of(getActivity()).get(StateMachine.class);
            super.onCreate(savedInstanceState);
        }

        @Override
        public GuidedActionsStylist onCreateActionsStylist() {
            return new GuidedActionsStylist() {
                @Override
                public int onProvideItemLayoutId() {
                    return R.layout.setup_text_input_item;
                }

                @Override
                public ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
                    LayoutInflater inflater = LayoutInflater.from(parent.getContext());
                    View v = inflater.inflate(onProvideItemLayoutId(viewType), parent, false);
                    return new GuidedActionsAlignUtil.SetupViewHolder(v);
                }
            };
        }

        @Override
        public void onCreateActions(
                @NonNull List<GuidedAction> actions, Bundle savedInstanceState) {
            Context context = getActivity();
            CharSequence prevIdentity = mUserChoiceInfo.getPageSummary(UserChoiceInfo.IDENTITY);
            mAction =
                    new GuidedAction.Builder(context)
                            .editable(true)
                            .title(prevIdentity == null ? "" : prevIdentity)
                            .build();
            actions.add(mAction);
        }

        @Override
        public void onResume() {
            super.onResume();
            openInEditMode(mAction);
        }

        @Override
        public long onGuidedActionEditedAndProceed(GuidedAction action) {
            final String identity = action.getTitle().toString();
            if (TextUtils.isEmpty(identity)) {
                return GuidedAction.ACTION_ID_CURRENT;
            }
            mUserChoiceInfo.put(UserChoiceInfo.IDENTITY, identity);
            mStateMachine.getListener().onComplete(this, StateMachine.CONTINUE);
            return action.getId();
        }
    }
}
