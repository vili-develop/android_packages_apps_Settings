/*
 * Copyright (C) 2024 Neoteric-OS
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
package com.android.settings.display;

import android.content.Context;
import android.os.SystemProperties;
import android.provider.Settings;
import android.text.TextUtils;

import androidx.annotation.NonNull;

import com.android.settings.R;
import com.android.settings.core.TogglePreferenceController;

/**
 * Toggle controller for switching between Adreno V (updatable) and Adreno R (system)
 * GPU drivers for apps. System processes always use the system driver.
 *
 * Uses the AOSP updatable GPU driver mechanism (Settings.Global.UPDATABLE_DRIVER_ALL_APPS):
 *   0 = Default (use opt-in list — only apps in OPT_IN_APPS get Adreno V)
 *   3 = Off (all apps forced to system driver / Adreno R)
 *
 * The toggle defaults to OFF. When enabled, only apps explicitly selected in the
 * per-app list will use the Adreno V driver.
 */
public class GpuDriverTogglePreferenceController extends TogglePreferenceController {

    private static final String PROPERTY_GFX_DRIVER = "ro.gfx.driver.0";

    // From Settings.Global — not exposed as public constants
    private static final int UPDATABLE_DRIVER_DEFAULT = 0;
    private static final int UPDATABLE_DRIVER_OFF = 3;

    public GpuDriverTogglePreferenceController(@NonNull Context context, @NonNull String key) {
        super(context, key);
    }

    @Override
    public int getAvailabilityStatus() {
        String driverPkg = SystemProperties.get(PROPERTY_GFX_DRIVER, "");
        return TextUtils.isEmpty(driverPkg) ? UNSUPPORTED_ON_DEVICE : AVAILABLE;
    }

    @Override
    public boolean isChecked() {
        int value = Settings.Global.getInt(
                mContext.getContentResolver(),
                Settings.Global.UPDATABLE_DRIVER_ALL_APPS,
                UPDATABLE_DRIVER_OFF);
        // Enabled when default (0) or production-all (1) — anything other than OFF (3)
        return value != UPDATABLE_DRIVER_OFF;
    }

    @Override
    public boolean setChecked(boolean isChecked) {
        return Settings.Global.putInt(
                mContext.getContentResolver(),
                Settings.Global.UPDATABLE_DRIVER_ALL_APPS,
                isChecked ? UPDATABLE_DRIVER_DEFAULT : UPDATABLE_DRIVER_OFF);
    }

    @Override
    public int getSliceHighlightMenuRes() {
        return R.string.menu_key_display;
    }
}
