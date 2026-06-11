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

package com.android.tv.twopanelsettings.slices

import android.content.Context
import android.net.Uri
import android.os.Bundle
import androidx.preference.Preference
import androidx.test.core.app.ApplicationProvider
import com.android.tv.twopanelsettings.slices.compat.Slice
import com.android.tv.twopanelsettings.slices.compat.SliceItem
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SlicePreferencesUtilTest {
    private lateinit var context: Context
    private val testUri = Uri.parse("content://test/slice")

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
    }

    private fun createSliceItem(hasProperties: Boolean, visibleValue: Boolean?): SliceItem {
        val sliceBuilder = Slice.Builder(testUri)
        if (hasProperties) {
            val bundle = Bundle()
            if (visibleValue != null) {
                bundle.putBoolean("isPreferenceVisible", visibleValue)
            }
            val propertiesItem = SliceItem(
                bundle,
                android.app.slice.SliceItem.FORMAT_BUNDLE,
                SlicesConstants.SUBTYPE_PROPERTIES,
                arrayOf()
            )
            sliceBuilder.addItem(propertiesItem)
        }
        val slice = sliceBuilder.build()
        return SliceItem(
            slice,
            android.app.slice.SliceItem.FORMAT_SLICE,
            SlicesConstants.TYPE_PREFERENCE,
            arrayOf()
        )
    }

    @Test
    fun testGetPreference_noVisibilityAttribute_defaultToVisible() {
        val item = createSliceItem(hasProperties = false, visibleValue = null)
        val preference = SlicePreferencesUtil.getPreference(
            item, context, null, false, null
        )
        assertNotNull(preference)
        assertTrue(preference!!.isVisible)
    }

    @Test
    fun testGetPreference_visibilityAttributeTrue_isVisible() {
        val item = createSliceItem(hasProperties = true, visibleValue = true)
        val preference = SlicePreferencesUtil.getPreference(
            item, context, null, false, null
        )
        assertNotNull(preference)
        assertTrue(preference!!.isVisible)
    }

    @Test
    fun testGetPreference_visibilityAttributeFalse_isInvisible() {
        val item = createSliceItem(hasProperties = true, visibleValue = false)
        val preference = SlicePreferencesUtil.getPreference(
            item, context, null, false, null
        )
        assertNotNull(preference)
        assertFalse(preference!!.isVisible)
    }
}
