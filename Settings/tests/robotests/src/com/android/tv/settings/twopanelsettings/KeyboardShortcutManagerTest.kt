/*
 * Copyright (C) 2026 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.android.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.android.tv.twopanelsettings

import android.content.Context
import android.view.KeyEvent
import androidx.preference.Preference
import androidx.preference.PreferenceManager
import androidx.preference.PreferenceScreen
import com.google.common.truth.Truth.assertThat
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class KeyboardShortcutManagerTest {
    private lateinit var context: Context
    private lateinit var preferenceScreen: PreferenceScreen
    private lateinit var manager: KeyboardShortcutManager

    @Before
    fun setUp() {
        context = RuntimeEnvironment.application
        val preferenceManager = PreferenceManager(context)
        preferenceScreen = preferenceManager.createPreferenceScreen(context)
        manager = KeyboardShortcutManager()
    }

    @Test
    fun testSequentialShortcut_success() {
        val pref = Preference(context).apply {
            extras.putIntArray("PreferenceKeyboardShortcut", intArrayOf(KeyEvent.KEYCODE_6, KeyEvent.KEYCODE_7))
            extras.putBoolean("PreferenceKeyboardShortcutSequential", true)
        }

        var clicked = false
        pref.setOnPreferenceClickListener {
            clicked = true
            true
        }
        preferenceScreen.addPreference(pref)

        // DOWN 6
        assertThat(manager.handleKeyEvent(preferenceScreen, createKeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_6))).isFalse()
        // UP 6
        assertThat(manager.handleKeyEvent(preferenceScreen, createKeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_6))).isFalse()

        // DOWN 7 (Matches shortcut)
        assertThat(manager.handleKeyEvent(preferenceScreen, createKeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_7))).isTrue()
        assertThat(clicked).isFalse()

        // UP 7 (Triggers click)
        assertThat(manager.handleKeyEvent(preferenceScreen, createKeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_7))).isTrue()
        assertThat(clicked).isTrue()
    }

    @Test
    fun testSequentialShortcut_failure_interrupted() {
        val pref = Preference(context).apply {
            extras.putIntArray("PreferenceKeyboardShortcut", intArrayOf(KeyEvent.KEYCODE_6, KeyEvent.KEYCODE_7))
            extras.putBoolean("PreferenceKeyboardShortcutSequential", true)
        }

        var clicked = false
        pref.setOnPreferenceClickListener {
            clicked = true
            true
        }
        preferenceScreen.addPreference(pref)

        // DOWN 6, UP 6
        manager.handleKeyEvent(preferenceScreen, createKeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_6))
        manager.handleKeyEvent(preferenceScreen, createKeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_6))

        // Intercepting key 5
        manager.handleKeyEvent(preferenceScreen, createKeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_5))
        manager.handleKeyEvent(preferenceScreen, createKeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_5))

        // DOWN 7
        assertThat(manager.handleKeyEvent(preferenceScreen, createKeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_7))).isFalse()
        // UP 7
        assertThat(manager.handleKeyEvent(preferenceScreen, createKeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_7))).isFalse()
        assertThat(clicked).isFalse()
    }

    @Test
    fun testSequentialShortcut_failure_longPress() {
        val pref = Preference(context).apply {
            extras.putIntArray("PreferenceKeyboardShortcut", intArrayOf(KeyEvent.KEYCODE_6, KeyEvent.KEYCODE_7))
            extras.putBoolean("PreferenceKeyboardShortcutSequential", true)
        }

        var clicked = false
        pref.setOnPreferenceClickListener {
            clicked = true
            true
        }
        preferenceScreen.addPreference(pref)

        // DOWN 6 (repeatCount = 0)
        manager.handleKeyEvent(preferenceScreen, createKeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_6))
        // DOWN 6 repeat (repeatCount = 1) -> Long press
        manager.handleKeyEvent(preferenceScreen, createKeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_6, 1))
        // UP 6
        manager.handleKeyEvent(preferenceScreen, createKeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_6))

        // DOWN 7
        assertThat(manager.handleKeyEvent(preferenceScreen, createKeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_7))).isFalse()
        assertThat(clicked).isFalse()
    }

    @Test
    fun testParallelShortcut_success() {
        val pref = Preference(context).apply {
            extras.putIntArray("PreferenceKeyboardShortcut", intArrayOf(KeyEvent.KEYCODE_A, KeyEvent.KEYCODE_B))
        }

        var clicked = false
        pref.setOnPreferenceClickListener {
            clicked = true
            true
        }
        preferenceScreen.addPreference(pref)

        // Press A
        assertThat(manager.handleKeyEvent(preferenceScreen, createKeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_A))).isFalse()
        // Press B (Matches shortcut!)
        assertThat(manager.handleKeyEvent(preferenceScreen, createKeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_B))).isTrue()

        // Release A (Verify shortcut still satisfied on release)
        assertThat(manager.handleKeyEvent(preferenceScreen, createKeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_A))).isTrue()
        assertThat(clicked).isTrue() // Triggered on release of first key!
    }

    @Test
    fun testParallelShortcut_failure_extraKey() {
        val pref = Preference(context).apply {
            extras.putIntArray("PreferenceKeyboardShortcut", intArrayOf(KeyEvent.KEYCODE_A, KeyEvent.KEYCODE_B))
        }

        var clicked = false
        pref.setOnPreferenceClickListener {
            clicked = true
            true
        }
        preferenceScreen.addPreference(pref)

        // Press A
        manager.handleKeyEvent(preferenceScreen, createKeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_A))
        // Press C (Extra key)
        manager.handleKeyEvent(preferenceScreen, createKeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_C))
        // Press B
        assertThat(manager.handleKeyEvent(preferenceScreen, createKeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_B))).isFalse() // Should not match because C is down

        // Release A
        assertThat(manager.handleKeyEvent(preferenceScreen, createKeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_A))).isFalse()
        assertThat(clicked).isFalse()
    }

    @Test
    fun testParallelShortcut_success_longPress() {
        val pref = Preference(context).apply {
            extras.putIntArray("PreferenceKeyboardShortcut", intArrayOf(KeyEvent.KEYCODE_A, KeyEvent.KEYCODE_B))
        }

        var clicked = false
        pref.setOnPreferenceClickListener {
            clicked = true
            true
        }
        preferenceScreen.addPreference(pref)

        // Press A
        manager.handleKeyEvent(preferenceScreen, createKeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_A))
        // Press B (Matches shortcut!)
        assertThat(manager.handleKeyEvent(preferenceScreen, createKeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_B))).isTrue()

        // Long press B repeat (should be ignored and consumed)
        assertThat(manager.handleKeyEvent(preferenceScreen, createKeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_B, 1))).isTrue()

        // Release B (Verify shortcut still satisfied on release)
        assertThat(manager.handleKeyEvent(preferenceScreen, createKeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_B))).isTrue()
        assertThat(clicked).isTrue()
    }

    private fun createKeyEvent(action: Int, keyCode: Int): KeyEvent {
        return KeyEvent(action, keyCode)
    }

    private fun createKeyEvent(action: Int, keyCode: Int, repeatCount: Int): KeyEvent {
        return KeyEvent(0L, 0L, action, keyCode, repeatCount)
    }
}
