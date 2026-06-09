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

import android.view.KeyEvent
import androidx.preference.Preference
import androidx.preference.PreferenceGroup

// Extension properties for cleaner Preference access
private val Preference.shortcut: IntArray?
    get() = extras.getIntArray("PreferenceKeyboardShortcut")

private val Preference.isSequential: Boolean
    get() = extras.getBoolean("PreferenceKeyboardShortcutSequential", false)

/**
 * Manages keyboard shortcuts for preferences (Konami code style).
 * It tracks the last 32 key events and matches them against shortcuts defined in preferences.
 * <p>
 * Sample use is illustrated in {@code com.android.tv.settings.accessories.ConnectedDevicesSliceProvider}.
 */
class KeyboardShortcutManager {

    private class RecordedKeyEvent(event: KeyEvent) {
        val keyCode: Int = event.keyCode
        val action: Int = event.action
        val isLongPress: Boolean = event.isLongPress || event.repeatCount > 0
    }

    private val eventQueue = ArrayList<RecordedKeyEvent>()
    private val currentlyPressedKeys = HashSet<Int>()
    private var savedPreference: Preference? = null

    /**
     * Resets the event queue and cleared saved preference states.
     */
    fun reset() {
        eventQueue.clear()
        currentlyPressedKeys.clear()
        savedPreference = null
    }

    /**
     * Handles a key event and checks if it matches any preference keyboard shortcut.
     *
     * @param rootGroup The root preference group to search for shortcuts.
     * @param event The key event to process.
     * @return {@code true} if the key event was consumed by matching a shortcut; {@code false} otherwise.
     */
    fun handleKeyEvent(rootGroup: PreferenceGroup?, event: KeyEvent): Boolean {
        val action = event.action
        val keyCode = event.keyCode

        // 1. Handle Long Press Repeats
        if (action == KeyEvent.ACTION_DOWN && (event.repeatCount > 0 || event.isLongPress)) {
            savedPreference?.let { savedPref ->
                if (!savedPref.isSequential) {
                    // Parallel: ignore long press repeats, do not record them
                    return true
                } else {
                    // Sequential: clear saved preference and allow event to be processed
                    savedPreference = null
                    return false
                }
            }
        }

        // 2. Clear saved parallel preference if an outside key is pressed down
        if (action == KeyEvent.ACTION_DOWN) {
            savedPreference?.let { savedPref ->
                val shortcutKeys = savedPref.shortcut
                if (shortcutKeys != null && !savedPref.isSequential && !shortcutKeys.contains(keyCode)) {
                    savedPreference = null
                }
            }
        }

        // Record event in the queue
        recordEvent(event)

        if (action == KeyEvent.ACTION_DOWN) {
            currentlyPressedKeys.add(keyCode)

            // Traverse preference tree to find a match
            if (savedPreference == null) {
                val matched = findMatchingPreference(rootGroup)
                if (matched != null) {
                    savedPreference = matched
                    return true // Consume event
                }
            }
        } else if (action == KeyEvent.ACTION_UP) {
            currentlyPressedKeys.remove(keyCode)

            savedPreference?.let { savedPref ->
                // Verify if the shortcut is still satisfied on release
                if (verifyShortcutRelease(savedPref)) {
                    // Trigger simulated click
                    savedPref.performClick()
                    reset()
                    return true // Consume event
                } else {
                    // Shortcut no longer valid, clear saved preference and allow normal processing
                    savedPreference = null
                }
            }
        }

        return false
    }

    private fun recordEvent(event: KeyEvent) {
        if (eventQueue.size >= QUEUE_LIMIT) {
            eventQueue.removeAt(0)
        }
        eventQueue.add(RecordedKeyEvent(event))
    }

    private fun findMatchingPreference(group: PreferenceGroup?): Preference? {
        if (group == null) return null
        for (i in 0 until group.preferenceCount) {
            val pref = group.getPreference(i)

            // Check this preference
            val shortcutKeys = pref.shortcut
            if (shortcutKeys != null && shortcutKeys.isNotEmpty()) {
                if (pref.isSequential) {
                    if (matchSequential(shortcutKeys, false)) {
                        return pref
                    }
                } else {
                    if (matchParallel(shortcutKeys)) {
                        return pref
                    }
                }
            }

            // Recurse into groups/categories (even if disabled or invisible)
            if (pref is PreferenceGroup) {
                val matched = findMatchingPreference(pref)
                if (matched != null) {
                    return matched
                }
            }
        }
        return null
    }

    private fun matchSequential(shortcut: IntArray, includeLastUp: Boolean): Boolean {
        val n = shortcut.size
        val requiredSize = if (includeLastUp) 2 * n else 2 * n - 1
        if (eventQueue.size < requiredSize) {
            return false
        }
        val queueSize = eventQueue.size
        val startIdx = queueSize - requiredSize

        for (j in 0 until requiredSize) {
            val event = eventQueue[startIdx + j]
            val keyIdx = j / 2
            val expectedKey = shortcut[keyIdx]
            val expectedAction = if (j % 2 == 0) KeyEvent.ACTION_DOWN else KeyEvent.ACTION_UP

            if (event.keyCode != expectedKey || event.action != expectedAction) {
                return false
            }
            if (expectedAction == KeyEvent.ACTION_DOWN && event.isLongPress) {
                return false
            }
        }
        return true
    }

    private fun matchParallel(shortcut: IntArray): Boolean {
        if (shortcut.size != currentlyPressedKeys.size) {
            return false
        }
        for (key in shortcut) {
            if (!currentlyPressedKeys.contains(key)) {
                return false
            }
        }
        return true
    }

    private fun verifyShortcutRelease(pref: Preference): Boolean {
        val shortcutKeys = pref.shortcut ?: return false
        if (shortcutKeys.isEmpty()) return false

        return if (pref.isSequential) {
            matchSequential(shortcutKeys, true)
        } else {
            true // Trigger on release of any key in the parallel chord
        }
    }

    companion object {
        private const val QUEUE_LIMIT = 32
    }
}
