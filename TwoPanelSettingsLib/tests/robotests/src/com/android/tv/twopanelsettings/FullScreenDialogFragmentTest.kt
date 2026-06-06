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

package com.android.tv.twopanelsettings

import android.view.View
import android.widget.Button
import androidx.fragment.app.FragmentActivity
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.shadows.ShadowLooper

@RunWith(RobolectricTestRunner::class)
class FullScreenDialogFragmentTest {

    @Test
    fun testInitialFocusOnNegativeButton_true() {
        val bundle = FullScreenDialogFragment.DialogBuilder()
            .setPositiveButton("Confirm")
            .setNegativeButton("Cancel")
            .setInitialFocusOnNegativeButton(true)
            .build()

        val fragment = FullScreenDialogFragment()
        fragment.arguments = bundle

        val activity = Robolectric.setupActivity(FragmentActivity::class.java)
        activity.supportFragmentManager.beginTransaction()
            .add(android.R.id.content, fragment)
            .commitNow()

        val view = fragment.requireView()
        val negativeButton = view.findViewById<Button>(R.id.negative_button)
        val positiveButton = view.findViewById<Button>(R.id.positive_button)

        // Configure buttons to be focusable in touch mode under mobile Robolectric environment
        negativeButton.isFocusableInTouchMode = true
        positiveButton.isFocusableInTouchMode = true

        // Grant window focus
        activity.window.decorView.dispatchWindowFocusChanged(true)

        // Manually dispatch global layout so that the listener in onViewCreated runs synchronously
        activity.window.decorView.viewTreeObserver.dispatchOnGlobalLayout()

        // Idle the looper to process any pending focus events
        ShadowLooper.idleMainLooper()

        assertTrue("negativeButton should have focus", negativeButton.isFocused || negativeButton.hasFocus())
        assertFalse("positiveButton should not have focus", positiveButton.isFocused || positiveButton.hasFocus())
    }

    @Test
    fun testInitialFocusOnNegativeButton_false() {
        val bundle = FullScreenDialogFragment.DialogBuilder()
            .setPositiveButton("Confirm")
            .setNegativeButton("Cancel")
            .setInitialFocusOnNegativeButton(false)
            .build()

        val fragment = FullScreenDialogFragment()
        fragment.arguments = bundle

        val activity = Robolectric.setupActivity(FragmentActivity::class.java)
        activity.supportFragmentManager.beginTransaction()
            .add(android.R.id.content, fragment)
            .commitNow()

        val view = fragment.requireView()
        val negativeButton = view.findViewById<Button>(R.id.negative_button)
        val positiveButton = view.findViewById<Button>(R.id.positive_button)

        // Configure buttons to be focusable in touch mode under mobile Robolectric environment
        negativeButton.isFocusableInTouchMode = true
        positiveButton.isFocusableInTouchMode = true

        // Grant window focus
        activity.window.decorView.dispatchWindowFocusChanged(true)

        // Manually dispatch global layout so that the listener in onViewCreated runs synchronously
        activity.window.decorView.viewTreeObserver.dispatchOnGlobalLayout()

        // Idle the looper to process any pending focus events
        ShadowLooper.idleMainLooper()

        assertFalse("negativeButton should not have focus", negativeButton.isFocused || negativeButton.hasFocus())
        assertTrue("positiveButton should have focus", positiveButton.isFocused || positiveButton.hasFocus())
    }
}
