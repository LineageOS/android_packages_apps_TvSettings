/*
 * Copyright (C) 2025 The Android Open Source Project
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
package com.android.tv.settings.widget;

import android.content.ComponentCallbacks2;
import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.util.LruCache;

import androidx.annotation.NonNull;

import com.android.tv.settings.R;
import com.android.tv.settings.overlay.FlavorUtils;

/** Modified version of IconDrawableFactory for TV icons */
public class TvIconDrawableFactory implements ComponentCallbacks2 {

  protected final Context mContext;
  protected final PackageManager mPm;

  private final LruCache<String, Drawable> mIconCache;

  private TvIconDrawableFactory(Context context) {
    mContext = context;
    mPm = context.getPackageManager();

    int maxCacheSize = mContext.getResources().getInteger(R.integer.config_icon_cache_max_size);

    mIconCache = new LruCache<String, Drawable>(maxCacheSize) {
      @Override
      protected int sizeOf(String key, Drawable drawable) {
        if (drawable instanceof BitmapDrawable) {
          Bitmap bitmap = ((BitmapDrawable) drawable).getBitmap();
          return bitmap != null ? bitmap.getAllocationByteCount() : 0;
        }
        return 1;
      }
    };

    mContext.registerComponentCallbacks(this);
  }

  public static TvIconDrawableFactory newInstance(Context context) {
    return new TvIconDrawableFactory(context);
  }

    /**
     * Returns a rounded application icon if the flavor is Two Panel settings.
     */
    public Drawable maybeGetRoundAppIcon(ApplicationInfo applicationInfo) {
        if (applicationInfo == null) {
            return null;
        }
        if (!FlavorUtils.isTwoPanel(mContext)) {
            return mPm.loadItemIcon(applicationInfo, applicationInfo);
        }
        String pkgName = applicationInfo.packageName;

        Drawable cachedIcon = mIconCache.get(pkgName);
        if (cachedIcon != null) {
            return cachedIcon;
        }

        Drawable packageManagerIcon = mPm.loadItemIcon(applicationInfo, applicationInfo);
        if (packageManagerIcon != null) {
            mIconCache.put(pkgName, packageManagerIcon);
        }

        return packageManagerIcon;
    }

  @Override
  public void onTrimMemory(int level) {
    if (level >= ComponentCallbacks2.TRIM_MEMORY_MODERATE
            || level == ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN) {
      mIconCache.evictAll();
    }
  }

  @Override
  public void onConfigurationChanged(@NonNull Configuration newConfig) {
  }

  @Override
  public void onLowMemory() {
    mIconCache.evictAll();
  }


}
