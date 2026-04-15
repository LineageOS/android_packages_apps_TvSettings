/*
 * Copyright (C) 2017 The Android Open Source Project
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

package com.android.tv.settings;

import static androidx.lifecycle.Lifecycle.Event.ON_CREATE;
import static androidx.lifecycle.Lifecycle.Event.ON_DESTROY;
import static androidx.lifecycle.Lifecycle.Event.ON_PAUSE;
import static androidx.lifecycle.Lifecycle.Event.ON_RESUME;
import static androidx.lifecycle.Lifecycle.Event.ON_START;
import static androidx.lifecycle.Lifecycle.Event.ON_STOP;

import static com.android.tv.settings.util.InstrumentationUtils.logPageFocused;

import android.animation.AnimatorInflater;
import android.annotation.CallSuper;
import android.app.tvsettings.TvSettingsEnums;
import android.content.Context;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.accessibility.AccessibilityEvent;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.leanback.preference.LeanbackPreferenceFragmentCompat;
import androidx.lifecycle.LifecycleObserver;
import androidx.lifecycle.LifecycleOwner;
import androidx.lifecycle.ViewModelProvider;
import androidx.preference.Preference;
import androidx.preference.PreferenceGroup;
import androidx.preference.PreferenceGroupAdapter;
import androidx.preference.PreferenceScreen;
import androidx.preference.PreferenceViewHolder;
import androidx.recyclerview.widget.RecyclerView;
import androidx.preference.PreferenceCategory;
import android.provider.Settings;

import com.android.settingslib.core.lifecycle.Lifecycle;
import com.android.settingslib.core.lifecycle.events.OnCreate;
import com.android.settingslib.core.lifecycle.events.OnResume;
import com.android.settingslib.core.lifecycle.events.OnStart;
import com.android.tv.settings.library.instrumentation.InstrumentedPreferenceFragment;
import com.android.tv.settings.overlay.FlavorUtils;
import com.android.tv.settings.util.SettingsPreferenceUtil;
import com.android.tv.settings.widget.SettingsViewModel;
import com.android.tv.settings.widget.TsPreference;
import com.android.tv.twopanelsettings.TwoPanelSettingsFragment;
import com.android.tv.twopanelsettings.slices.SliceSeekbarPreference;
import com.android.tv.twopanelsettings.slices.SliceShard;

import java.util.Collections;

/**
 * A {@link LeanbackPreferenceFragmentCompat} that has hooks to observe fragment lifecycle events
 * and allow for instrumentation.
 */
public abstract class SettingsPreferenceFragment extends InstrumentedPreferenceFragment
        implements LifecycleOwner,
        TwoPanelSettingsFragment.PreviewableComponentCallback,
        TwoPanelSettingsFragment.SliceFragmentCallback {
    private static final int PROGRESS_BAR_DELAY_MS=500;
    private final Lifecycle mLifecycle = new Lifecycle(this) {
        @Override
        @SuppressWarnings("deprecation") // Need to call legacy lifecycle methods.
        public void addObserver(LifecycleObserver observer) {
            super.addObserver(observer);
            if (observer instanceof OnCreate && getCurrentState().isAtLeast(State.CREATED)) {
                ((OnCreate) observer).onCreate(null);
            }

            if (observer instanceof OnStart && getCurrentState().isAtLeast(State.STARTED)) {
                ((OnStart) observer).onStart();
            }

            if (observer instanceof OnResume && getCurrentState().isAtLeast(State.RESUMED)) {
                ((OnResume) observer).onResume();
            }
        }
    };

    @Nullable private SliceShard mSliceShard;
    private boolean mIsAccessibilityEnabled;
    private PreferenceGroupAdapter mPreferenceGroupAdapter;

    // Rename getLifecycle() to getSettingsLifecycle() as androidx Fragment has already implemented
    // getLifecycle(), overriding here would cause unexpected crash in framework.
    @NonNull
    public Lifecycle getSettingsLifecycle() {
        return mLifecycle;
    }

    public SettingsPreferenceFragment() {
    }

    @CallSuper
    @Override
    public void onAttach(Context context) {
        super.onAttach(context);
        mLifecycle.onAttach(context);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onActivityCreated(@Nullable Bundle savedInstanceState) {
        super.onActivityCreated(savedInstanceState);
        if (savedInstanceState != null && mSliceShard != null) {
            mSliceShard.onRestoreInstanceState(savedInstanceState);
        }
        if (FlavorUtils.isTwoPanel(getContext())) {
            mIsAccessibilityEnabled = getA11yState();
        }
    }

    @CallSuper
    @Override
    public void onCreate(Bundle savedInstanceState) {
        mLifecycle.onCreate(savedInstanceState);
        mLifecycle.handleLifecycleEvent(ON_CREATE);
        super.onCreate(savedInstanceState);
        if (getCallbackFragment() != null
                && !(getCallbackFragment() instanceof TwoPanelSettingsFragment)) {
            logPageFocused(getPageId(), true);
        }
    }

    @NonNull
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
            Bundle savedInstanceState) {
        View view = super.onCreateView(inflater, container, savedInstanceState);
        LayoutInflater themedInflater = LayoutInflater.from(view.getContext());
        ViewGroup newContainer = (ViewGroup)  themedInflater.inflate(
                R.layout.tv_settings_progress_bar, container, false);
        newContainer.addView(view);
        return newContainer;
    }

    public void showProgressBar(boolean toShow) {
        if (getView() == null) {
            return;
        }

        View progressBar = requireView().requireViewById(R.id.tv_settings_progress_bar);
        if (toShow) {
            progressBar.bringToFront();
            progressBar.setAlpha(0f);
            progressBar.setVisibility(View.VISIBLE);
            progressBar.animate().alpha(1f).setStartDelay(PROGRESS_BAR_DELAY_MS)
                    .setDuration(getResources().getInteger(android.R.integer.config_shortAnimTime));
        } else {
            progressBar.setVisibility(View.GONE);
        }
    }

    public void setSubtitle(@Nullable CharSequence subtitle) {
        getPreferenceScreen().setSummary(subtitle);
        if (getView() == null) {
            return;
        }

        // Title is set in LeanbackPreferenceCompat parent class
        // Subtitle is set here because base leanbackpreference doesn't have a summary.
        TextView subtitleView = requireView().findViewById(R.id.DecorSubtitleId);
        if (subtitleView == null) {
            return;
        }

        if (!TextUtils.isEmpty(subtitle)) {
            subtitleView.setText(subtitle);
            subtitleView.setVisibility(View.VISIBLE);
        } else {
            subtitleView.setVisibility(View.GONE);
        }
    }

    public void setIcon(@Nullable Drawable icon) {}

    public void attachSliceShard(SliceShard sliceShard) {
        this.mSliceShard = sliceShard;
    }

    @Override
    public void onPreferenceFocused(Preference preference) {
        if (mSliceShard != null) {
            mSliceShard.onPreferenceFocused(preference);
        }
    }

    @Override
    public void onSeekbarPreferenceChanged(SliceSeekbarPreference preference, int addValue) {
        if (mSliceShard != null) {
            mSliceShard.onSeekbarPreferenceChanged(preference, addValue);
        }
    }

    @Override
    public boolean onPreferenceTreeClick(Preference preference) {
        return (mSliceShard != null && mSliceShard.onPreferenceTreeClick(preference))
                || super.onPreferenceTreeClick(preference);
    }

    // While the default of relying on text language to determine gravity works well in general,
    // some page titles (e.g., SSID as Wifi details page title) are dynamic and can be in different
    // languages. This can cause some complex gravity issues. For example, Wifi details page in RTL
    // showing an English SSID title would by default align the title to the left, which is
    // incorrectly considered as START in RTL.
    // We explicitly set the title gravity to RIGHT in RTL cases to remedy this issue.
    @Override
    public void onViewCreated(View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        if (view != null) {
            TextView titleView = view.findViewById(R.id.decor_title);
            // We rely on getResources().getConfiguration().getLayoutDirection() instead of
            // view.isLayoutRtl() as the latter could return false in some complex scenarios even if
            // it is RTL.
            if (titleView != null
                    && getResources().getConfiguration().getLayoutDirection()
                    == View.LAYOUT_DIRECTION_RTL) {
                titleView.setGravity(Gravity.RIGHT);
            }
            if (FlavorUtils.isTwoPanel(getContext())) {
                ViewGroup decor = view.findViewById(R.id.decor_title_container);
                if (decor != null) {
                    decor.setOutlineProvider(null);
                }
                setSubtitle(getPreferenceScreen().getSummary());
            } else {
                // We only want to set the title in this location for one-panel settings.
                // TwoPanelSettings behavior is handled moveToPanel in TwoPanelSettingsFragment
                // since we only want the active/main panel to announce its title.
                // For some reason, setAccessibiltyPaneTitle interferes with the initial a11y focus
                // of this screen.
                if (getActivity().getWindow() != null) {
                    getActivity().getWindow().setTitle(getPreferenceScreen().getTitle());
                    view.sendAccessibilityEvent(AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED);
                }

                // Only the one-panel settings should be set as unrestricted keep-clear areas
                // because they are a side panel, so the PiP can be moved next to it.
                view.addOnLayoutChangeListener((v, l, t, r, b, oldL, oldT, oldR, oldB) -> {
                    view.setUnrestrictedPreferKeepClearRects(
                            Collections.singletonList(new Rect(0, 0, r - l, b - t)));
                });

            }
            // For Two Panel Settings determine clipping per-view
            if (!FlavorUtils.isTwoPanel(getContext())) {
                removeAnimationClipping(view);
            }
        }
        SettingsViewModel settingsViewModel = new ViewModelProvider(this.getActivity(),
                ViewModelProvider.AndroidViewModelFactory.getInstance(
                        this.getActivity().getApplication())).get(SettingsViewModel.class);
        iteratePreferenceAndSetObserver(settingsViewModel, getPreferenceScreen());
    }

    private void iteratePreferenceAndSetObserver(SettingsViewModel viewModel,
            PreferenceGroup preferenceGroup) {
        for (int i = 0; i < preferenceGroup.getPreferenceCount(); i++) {
            Preference pref = preferenceGroup.getPreference(i);
            if (pref instanceof TsPreference
                    && ((TsPreference) pref).updatableFromGoogleSettings()) {
                viewModel.getVisibilityLiveData(
                        SettingsPreferenceUtil.getCompoundKey(this, pref))
                        .observe(getViewLifecycleOwner(), (Boolean b) -> pref.setVisible(b));
            }
            if (pref instanceof PreferenceGroup) {
                iteratePreferenceAndSetObserver(viewModel, (PreferenceGroup) pref);
            }
        }
    }

    protected void removeAnimationClipping(View v) {
        if (v instanceof ViewGroup) {
            ((ViewGroup) v).setClipChildren(false);
            ((ViewGroup) v).setClipToPadding(false);
            for (int index = 0; index < ((ViewGroup) v).getChildCount(); index++) {
                View child = ((ViewGroup) v).getChildAt(index);
                removeAnimationClipping(child);
            }
        }
    }

    @Override
    protected RecyclerView.Adapter onCreateAdapter(PreferenceScreen preferenceScreen) {
        mPreferenceGroupAdapter = new PreferenceGroupAdapter(preferenceScreen) {
            @Override
            @NonNull
            public PreferenceViewHolder onCreateViewHolder(@NonNull ViewGroup parent,
                    int viewType) {
                PreferenceViewHolder vh = super.onCreateViewHolder(parent, viewType);
                if (FlavorUtils.isTwoPanel(getContext())) {
                    vh.itemView.setStateListAnimator(AnimatorInflater.loadStateListAnimator(
                            getContext(), R.animator.preference));
                }
                vh.itemView.setOnTouchListener((v, e) -> {
                    if (e.getActionMasked() == MotionEvent.ACTION_DOWN
                            && isPrimaryKey(e.getButtonState())) {
                        vh.itemView.requestFocus();
                        v.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN,
                                KeyEvent.KEYCODE_DPAD_CENTER));
                        return true;
                    } else if (e.getActionMasked() == MotionEvent.ACTION_UP
                            && isPrimaryKey(e.getButtonState())) {
                        v.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_UP,
                                KeyEvent.KEYCODE_DPAD_CENTER));
                        return true;
                    }
                    return false;
                });
                vh.itemView.setOnHoverListener((v, e) -> {
                    // Only request focus for hovered in touch mode.
                    if (!vh.itemView.isInTouchMode()) {
                        return false;
                    }
                    if (e.getActionMasked() == MotionEvent.ACTION_HOVER_ENTER
                            && isPrimaryKey(e.getButtonState())) {
                        vh.itemView.requestFocus();
                        return true;
                    } else if (e.getActionMasked() == MotionEvent.ACTION_HOVER_EXIT
                            && isPrimaryKey(e.getButtonState())) {
                        vh.itemView.clearFocus();
                        return true;
                    }
                    return false;
                });
                vh.itemView.setFocusable(true);
                vh.itemView.setFocusableInTouchMode(true);
                return vh;
            }
        };
        return mPreferenceGroupAdapter;
    }

    @Override
    public void setPreferenceScreen(PreferenceScreen preferenceScreen) {
        mLifecycle.setPreferenceScreen(preferenceScreen);
        super.setPreferenceScreen(preferenceScreen);
    }

    @CallSuper
    @Override
    public void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        mLifecycle.onSaveInstanceState(outState);
        if (mSliceShard != null) {
            mSliceShard.onSaveInstanceState(outState);
        }
    }

    @CallSuper
    @Override
    public void onStart() {
        mLifecycle.handleLifecycleEvent(ON_START);
        super.onStart();
        if (FlavorUtils.isTwoPanel(getContext()) && mIsAccessibilityEnabled != getA11yState()) {
            mIsAccessibilityEnabled = getA11yState();
            mPreferenceGroupAdapter.notifyDataSetChanged();
        }
    }

    @CallSuper
    @Override
    public void onResume() {
        super.onResume();
        mLifecycle.handleLifecycleEvent(ON_RESUME);
        if (getCallbackFragment() instanceof TwoPanelSettingsFragment) {
            TwoPanelSettingsFragment parentFragment =
                    (TwoPanelSettingsFragment) getCallbackFragment();
            parentFragment.addListenerForFragment(this);
        }
    }

    // This should only be invoked if the parent Fragment is TwoPanelSettingsFragment.
    @CallSuper
    @Override
    public void onArriveAtMainPanel(boolean forward) {
        logPageFocused(getPageId(), forward);
    }

    @CallSuper
    @Override
    public void onPause() {
        mLifecycle.handleLifecycleEvent(ON_PAUSE);
        super.onPause();
        if (getCallbackFragment() instanceof TwoPanelSettingsFragment) {
            TwoPanelSettingsFragment parentFragment =
                    (TwoPanelSettingsFragment) getCallbackFragment();
            parentFragment.removeListenerForFragment(this);
        }
    }

    @CallSuper
    @Override
    public void onStop() {
        mLifecycle.handleLifecycleEvent(ON_STOP);
        super.onStop();
    }

    @CallSuper
    @Override
    public void onDestroy() {
        mLifecycle.handleLifecycleEvent(ON_DESTROY);
        super.onDestroy();
    }

    @CallSuper
    @Override
    public void onCreateOptionsMenu(final Menu menu, final MenuInflater inflater) {
        mLifecycle.onCreateOptionsMenu(menu, inflater);
        super.onCreateOptionsMenu(menu, inflater);
    }

    @CallSuper
    @Override
    public void onPrepareOptionsMenu(final Menu menu) {
        mLifecycle.onPrepareOptionsMenu(menu);
        super.onPrepareOptionsMenu(menu);
    }

    @CallSuper
    @Override
    public boolean onOptionsItemSelected(final MenuItem menuItem) {
        boolean lifecycleHandled = mLifecycle.onOptionsItemSelected(menuItem);
        if (!lifecycleHandled) {
            return super.onOptionsItemSelected(menuItem);
        }
        return lifecycleHandled;
    }

    @Override
    public RecyclerView onCreateRecyclerView(
            LayoutInflater inflater,
            ViewGroup parent,
            Bundle savedInstanceState) {
        RecyclerView recyclerView =
            super.onCreateRecyclerView(inflater, parent, savedInstanceState);

        if (FlavorUtils.isTwoPanel(getContext()) && recyclerView != null && getContext() != null) {
            recyclerView.addItemDecoration(new FirstCategoryNoPaddingDecoration(requireContext()));


            recyclerView.addOnChildAttachStateChangeListener(
                new RecyclerView.OnChildAttachStateChangeListener() {
                @Override
                public void onChildViewAttachedToWindow(@NonNull View view) {
                    if (mIsAccessibilityEnabled) {
                        view.setFocusable(true);
                    }
                }

                @Override
                public void onChildViewDetachedFromWindow(@NonNull View view) {
                }
            });
        }


        return recyclerView;
    }

    private static class FirstCategoryNoPaddingDecoration extends RecyclerView.ItemDecoration {
        private Context context;

        public FirstCategoryNoPaddingDecoration(Context context) {
            this.context = context;
        }

        @Override
        public void getItemOffsets(
                @NonNull Rect outRect,
                @NonNull View view,
                @NonNull RecyclerView parent,
                @NonNull RecyclerView.State state) {
            super.getItemOffsets(outRect, view, parent, state);

            int position = parent.getChildAdapterPosition(view);

            RecyclerView.Adapter adapter = parent.getAdapter();

            if (position == RecyclerView.NO_POSITION
                    || !(adapter instanceof PreferenceGroupAdapter)) {
                return;
            }

            PreferenceGroupAdapter preferenceAdapter = (PreferenceGroupAdapter) adapter;

            if (position < preferenceAdapter.getItemCount()) {
                Preference preference = preferenceAdapter.getItem(position);

                if (position > 0 && preference instanceof PreferenceCategory) {
                    int preferenceCategoryTopOffset = context.getResources()
                            .getDimensionPixelSize(
                                    R.dimen.preference_category_top_decoration);
                    outRect.top += preferenceCategoryTopOffset;
                }
            }
        }
    }

    /** Subclasses should override this to use their own PageId for statsd logging. */
    protected int getPageId() {
        return TvSettingsEnums.PAGE_CLASSIC_DEFAULT;
    }

    // check if such motion event should translate to key event DPAD_CENTER
    private boolean isPrimaryKey(int buttonState) {
        return buttonState == MotionEvent.BUTTON_PRIMARY
                || buttonState == MotionEvent.BUTTON_STYLUS_PRIMARY
                || buttonState == 0;  // motion events which creates by UI Automator
    }

    private boolean getA11yState() {
        if (getActivity() == null) {
            return false;
        }
        return Settings.Secure.getInt(
                getActivity().getContentResolver(),
                Settings.Secure.ACCESSIBILITY_ENABLED, 0) == 1;
    }
}
