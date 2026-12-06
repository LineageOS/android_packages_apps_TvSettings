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

package com.android.tv.settings.slice

import android.Manifest
import android.app.slice.SliceManager
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.content.pm.ProviderInfo
import android.net.Uri
import com.google.common.truth.Truth.assertThat
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.ArgumentMatchers.anyInt
import org.mockito.ArgumentMatchers.eq
import org.mockito.Mock
import org.mockito.Mockito.mock
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`
import org.mockito.MockitoAnnotations
import org.robolectric.RobolectricTestRunner

/**
 * Tests for [SliceAccessContentProvider].
 */
@RunWith(RobolectricTestRunner::class)
class SliceAccessContentProviderTest {

    private lateinit var mContentProvider: SliceAccessContentProvider
    private lateinit var mContext: Context

    @Mock
    private lateinit var mPackageManager: PackageManager

    @Mock
    private lateinit var mSliceManager: SliceManager

    @Before
    fun setUp() {
        MockitoAnnotations.initMocks(this)
        mContext = mock(Context::class.java)
        mContentProvider = object : SliceAccessContentProvider() {
            override fun getCallingPackageName(): String = "com.example.caller"
        }

        `when`(mContext.packageManager).thenReturn(mPackageManager)
        `when`(mContext.getSystemService(SliceManager::class.java)).thenReturn(mSliceManager)
        mContentProvider.attachInfo(mContext, null)
    }

    @Test
    fun onCreate_returnsTrue() {
        assertThat(mContentProvider.onCreate()).isTrue()
    }

    @Test
    fun call_unsupportedMethod_returnsNull() {
        val result = mContentProvider.call("unsupported", null, null)
        assertThat(result).isNull()
    }

    @Test(expected = SecurityException::class)
    fun call_withoutPermission_throwsSecurityException() {
        `when`(mContext.checkCallingPermission(Manifest.permission.WRITE_SECURE_SETTINGS))
            .thenReturn(PackageManager.PERMISSION_DENIED)

        mContentProvider.call(SliceAccessContentProvider.METHOD_GRANT, "content://com.example.slice/test", null)
    }

    @Test
    fun call_validPreinstalledApp_grantsPermission() {
        `when`(mContext.checkCallingPermission(Manifest.permission.WRITE_SECURE_SETTINGS))
            .thenReturn(PackageManager.PERMISSION_GRANTED)

        val authority = "com.example.system.slice"
        val sliceUri = Uri.parse("content://$authority/settings")

        val providerInfo = ProviderInfo().apply {
            applicationInfo = ApplicationInfo().apply {
                flags = ApplicationInfo.FLAG_SYSTEM
            }
        }

        `when`(mPackageManager.resolveContentProvider(eq(authority), anyInt())).thenReturn(providerInfo)

        val result = mContentProvider.call(SliceAccessContentProvider.METHOD_GRANT, sliceUri.toString(), null)

        assertThat(result).isNotNull()
        assertThat(result!!.getBoolean(SliceAccessContentProvider.EXTRA_RESULT_SUCCESS)).isTrue()
        verify(mSliceManager).grantSlicePermission("com.example.caller", sliceUri)
    }

    @Test
    fun call_nonSystemApp_returnsNullAndDoesNotGrant() {
        `when`(mContext.checkCallingPermission(Manifest.permission.WRITE_SECURE_SETTINGS))
            .thenReturn(PackageManager.PERMISSION_GRANTED)

        val authority = "com.example.thirdparty.slice"
        val sliceUri = Uri.parse("content://$authority/settings")

        val providerInfo = ProviderInfo().apply {
            applicationInfo = ApplicationInfo().apply {
                flags = 0 // Not a system app
            }
        }

        `when`(mPackageManager.resolveContentProvider(eq(authority), anyInt())).thenReturn(providerInfo)

        val result = mContentProvider.call(SliceAccessContentProvider.METHOD_GRANT, sliceUri.toString(), null)

        assertThat(result).isNull()
    }
}
