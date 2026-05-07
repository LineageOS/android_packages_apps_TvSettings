/*
 * Copyright (C) 2023 The Android Open Source Project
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

package com.android.tv.settings.util;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.util.Log;

import java.util.List;
import java.util.Objects;

/**
 * Utilities to sanitize external intents
 */
public final class SafeIntents {
    private static final int UNSAFE_GRANT_FLAGS =
            Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION
            | Intent.FLAG_GRANT_PREFIX_URI_PERMISSION
            | Intent.FLAG_GRANT_READ_URI_PERMISSION
            | Intent.FLAG_GRANT_WRITE_URI_PERMISSION;

    /**
     * Returns an intent safe to callback to the app that supplied it.
     */
    public static Intent forCallback(Intent intent) {
        Intent safeIntent = new Intent(intent);
        safeIntent.removeFlags(UNSAFE_GRANT_FLAGS);
        return safeIntent;
    }

    /**
     * Intents with content theme can return inconsistent metadata, leading to
     * security issues between check and invocation.
     */
    public static boolean isSafeToLaunch(Intent intent) {
        return !Objects.equals("content", intent.getScheme());
    }

    /**
     * Finds a system application or updated system application that handles the given implicit
     * intent, and launches it explicitly.
     *
     * @param context The context to use for querying and starting the activity.
     * @param implicitIntent The implicit intent to resolve.
     * @return true if a system app was found and launched, false otherwise.
     */
    public static boolean launchIfSystemApp(Context context, Intent implicitIntent) {
        PackageManager pm = context.getPackageManager();
        List<ResolveInfo> resolveInfos = pm.queryIntentActivities(implicitIntent, 0);
        for (ResolveInfo ri : resolveInfos) {
            if (ri.activityInfo != null && ri.activityInfo.applicationInfo != null) {
                int flags = ri.activityInfo.applicationInfo.flags;
                if ((flags & ApplicationInfo.FLAG_SYSTEM) != 0
                        || (flags & ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0) {
                    Intent explicitIntent = new Intent(implicitIntent);
                    explicitIntent.setComponent(new ComponentName(
                            ri.activityInfo.packageName, ri.activityInfo.name));
                    if (!(context instanceof Activity)) {
                        explicitIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    }
                    context.startActivity(explicitIntent);
                    return true;
                }
            }
        }
        Log.e("SafeIntents", "No system app found for intent: " + implicitIntent);
        return false;
    }

    private SafeIntents() {}
}
