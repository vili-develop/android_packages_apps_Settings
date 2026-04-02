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

import android.content.ContentResolver;
import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.provider.Settings;

import androidx.preference.Preference;
import androidx.preference.PreferenceGroup;
import androidx.preference.PreferenceScreen;
import androidx.preference.SwitchPreferenceCompat;

import com.android.settings.core.BasePreferenceController;

import java.text.Collator;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Controller that populates a PreferenceCategory with a checkbox for each
 * installed non-system app, allowing the user to opt specific apps into
 * the Adreno V updatable GPU driver.
 *
 * Opted-in apps are stored in Settings.Global.UPDATABLE_DRIVER_PRODUCTION_OPT_IN_APPS
 * as a comma-separated package name list.
 */
public class GpuDriverAppExclusionController extends BasePreferenceController
        implements Preference.OnPreferenceChangeListener {

    private final ContentResolver mContentResolver;
    private final Set<String> mOptInApps;
    private PreferenceGroup mPreferenceGroup;

    public GpuDriverAppExclusionController(Context context, String key) {
        super(context, key);
        mContentResolver = context.getContentResolver();
        mOptInApps = loadOptInApps();
    }

    @Override
    public int getAvailabilityStatus() {
        return AVAILABLE;
    }

    @Override
    public void displayPreference(PreferenceScreen screen) {
        super.displayPreference(screen);
        mPreferenceGroup = screen.findPreference(getPreferenceKey());
        if (mPreferenceGroup == null) return;

        final PackageManager pm = mContext.getPackageManager();
        final List<ApplicationInfo> apps = pm.getInstalledApplications(0);
        final List<AppEntry> entries = new ArrayList<>();

        for (ApplicationInfo app : apps) {
            // Only show non-system apps + updated system apps (like Gboard)
            if ((app.flags & ApplicationInfo.FLAG_SYSTEM) == 0
                    || (app.flags & ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0) {
                String label = pm.getApplicationLabel(app).toString();
                entries.add(new AppEntry(app.packageName, label));
            }
        }

        Collections.sort(entries, (a, b) -> Collator.getInstance().compare(a.label, b.label));

        for (AppEntry entry : entries) {
            SwitchPreferenceCompat pref = new SwitchPreferenceCompat(mPreferenceGroup.getContext());
            pref.setKey(entry.packageName);
            pref.setTitle(entry.label);
            pref.setSummary(entry.packageName);
            pref.setChecked(mOptInApps.contains(entry.packageName));
            pref.setOnPreferenceChangeListener(this);
            mPreferenceGroup.addPreference(pref);
        }
    }

    @Override
    public boolean onPreferenceChange(Preference preference, Object newValue) {
        boolean enabled = (boolean) newValue;
        String packageName = preference.getKey();

        if (enabled) {
            mOptInApps.add(packageName);
        } else {
            mOptInApps.remove(packageName);
        }

        Settings.Global.putString(mContentResolver,
                Settings.Global.UPDATABLE_DRIVER_PRODUCTION_OPT_IN_APPS,
                String.join(",", mOptInApps));

        return true;
    }

    private Set<String> loadOptInApps() {
        String value = Settings.Global.getString(mContentResolver,
                Settings.Global.UPDATABLE_DRIVER_PRODUCTION_OPT_IN_APPS);
        if (value == null || value.isEmpty()) {
            return new HashSet<>();
        }
        Set<String> set = new HashSet<>(Arrays.asList(value.split(",")));
        set.remove("");
        return set;
    }

    private static class AppEntry {
        final String packageName;
        final String label;

        AppEntry(String packageName, String label) {
            this.packageName = packageName;
            this.label = label;
        }
    }
}
