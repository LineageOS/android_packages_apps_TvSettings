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
import android.content.ContentProvider
import android.content.ContentValues
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.database.Cursor
import android.net.Uri
import android.os.Bundle
import android.util.Log
import com.android.tv.twopanelsettings.slices.ContextSingleton
import com.android.tv.twopanelsettings.slices.TvSettingsSliceProvider

/**
 * A ContentProvider that allows authorized 1P applications holding [Manifest.permission.WRITE_SECURE_SETTINGS]
 * to request slice access permissions for slice providers associated with settings screens.
 *
 * This implementation follows the existing published policy in [TvSettingsSliceProvider], which
 * automatically grants slice access permissions to callers holding [Manifest.permission.WRITE_SECURE_SETTINGS].
 *
 * To prevent granting access to arbitrary third-party slice providers, requests are validated
 * to ensure the target slice provider authority resolves to a preinstalled (system) or updated
 * preinstalled (updated system) application. The call used only controls access to slices and
 * does not enable otherwise unavailable access to other content providers.
 */
open class SliceAccessContentProvider : ContentProvider() {

    override fun onCreate(): Boolean = true

    protected open fun getCallingPackageName(): String? = callingPackage

    override fun call(method: String, rawUri: String?, extras: Bundle?): Bundle? {
        if (method != METHOD_GRANT) {
            Log.w(TAG, "Unsupported method called: $method")
            return null
        }

        val ctx = context ?: return null.also { Log.e(TAG, "Context is null") }

        if (ctx.checkCallingPermission(Manifest.permission.WRITE_SECURE_SETTINGS) != PackageManager.PERMISSION_GRANTED) {
            throw SecurityException("Caller must hold WRITE_SECURE_SETTINGS permission.") // Double check just in case, though enforced in manifest.
        }

        val caller = getCallingPackageName() ?: return null.also { Log.e(TAG, "Calling package could not be determined.") }

        val sliceUri = rawUri?.let { Uri.parse(it) } ?: return null.also { Log.e(TAG, "No slice URI provided in request.") }
        val authority = sliceUri.authority ?: return null.also { Log.e(TAG, "Slice URI missing authority: $sliceUri") }

        // Validate that authority resolves to a preinstalled or updated preinstalled app to avoid granting access to
        // arbitrary 3p slice providers unrelated to Tv Settings.
        val resolveFlags = PackageManager.MATCH_DIRECT_BOOT_AWARE or
                PackageManager.MATCH_DIRECT_BOOT_UNAWARE or
                PackageManager.MATCH_DISABLED_COMPONENTS
        val flags = ctx.packageManager.resolveContentProvider(authority, resolveFlags)?.applicationInfo?.flags ?: 0
        val isSystemOrUpdatedSystem = (flags and (ApplicationInfo.FLAG_SYSTEM or ApplicationInfo.FLAG_UPDATED_SYSTEM_APP)) != 0

        if (!isSystemOrUpdatedSystem) {
            Log.w(TAG, "Slice provider $authority is not a preinstalled or updated preinstalled app.")
            return null
        }

        // Grant slice permission to the calling package.
        return try {
            ContextSingleton.getInstance().grantFullAccess(ctx, sliceUri.toString(), caller)
            Bundle().apply { putBoolean(EXTRA_RESULT_SUCCESS, true) }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to grant slice permission for $sliceUri to $caller", e)
            null
        }
    }

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?
    ): Cursor? = null

    override fun getType(uri: Uri): String? = null

    override fun insert(uri: Uri, values: ContentValues?): Uri? = null

    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int = 0

    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?): Int = 0

    companion object {
        private const val TAG = "SliceAccessContentProvider"
        const val AUTHORITY = "com.android.tv.settings.sliceaccessprovider"
        const val METHOD_GRANT = "grant"
        const val EXTRA_RESULT_SUCCESS = "success"
    }
}
