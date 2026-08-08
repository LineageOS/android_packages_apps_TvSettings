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

import android.content.Context;
import android.graphics.drawable.Drawable;
import android.hardware.input.InputManager;
import android.hardware.input.KeyboardLayout;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.Keep;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.android.tv.settings.R;
import com.android.tv.twopanelsettings.slices.InfoFragment;

import java.util.Objects;

/**
 * Fragment to display the keyboard layout preview and title in the right panel.
 */
@Keep
public class KeyboardLayoutPreviewFragment extends InfoFragment {

    /** Bundle argument key for the physical keyboard layout descriptor string. */
    public static final String EXTRA_LAYOUT_DESCRIPTOR = "layout_descriptor";

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.keyboard_layout_preview, container, false);

        Context context = requireContext();
        TextView layoutLabelView = view.findViewById(R.id.keyboard_preview_name);
        ImageView previewImageView = view.findViewById(R.id.keyboard_preview_image);

        InputManager inputManager = Objects.requireNonNull(
                context.getSystemService(InputManager.class));
        Bundle args = requireArguments();
        String layoutDescriptor = args.getString(EXTRA_LAYOUT_DESCRIPTOR);

        KeyboardLayout layout = layoutDescriptor != null
                ? inputManager.getKeyboardLayout(layoutDescriptor)
                : null;

        int previewWidth = context.getResources().getDimensionPixelSize(
                R.dimen.keyboard_layout_preview_width);
        int previewHeight = context.getResources().getDimensionPixelSize(
                R.dimen.keyboard_layout_preview_height);
        Drawable preview = inputManager.getKeyboardLayoutPreview(
                layout, previewWidth, previewHeight);

        if (preview == null) {
            view.setVisibility(View.GONE);
            return view;
        }

        CharSequence layoutName;
        if (layout != null) {
            layoutName = layout.getLabel();
        } else {
            layoutName = context.getString(
                    R.string.keyboard_layout_automatic,
                    context.getString(R.string.default_keyboard_layout));
        }
        layoutLabelView.setText(layoutName);
        previewImageView.setContentDescription(context.getString(
                R.string.keyboard_layout_preview_content_description, layoutName));
        previewImageView.setImageDrawable(preview);
        view.setVisibility(View.VISIBLE);

        return view;
    }

    @Override
    public void updateInfoFragment() {
        // No-op as this is hosting a static info preview panel
    }
}
