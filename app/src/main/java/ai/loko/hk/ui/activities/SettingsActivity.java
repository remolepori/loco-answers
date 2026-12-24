/*
 *   Copyright (C) 2018 SHUBHAM TYAGI
 *
 *    This file is part of Trivia Hack.
 *     Licensed under the GNU GENERAL PUBLIC LICENSE, Version 3.0 (the "License"); you may not
 *     use this file except in compliance with the License. You may obtain a copy of
 *     the License at
 *
 *     https://www.gnu.org/licenses/gpl-3.0
 *
 *    Trivia Hack is free software: you can redistribute it and/or modify
 *    it under the terms of the GNU General Public License as published by
 *    the Free Software Foundation, either version 3 of the License, or
 *    (at your option) any later version.
 *
 *     You should have received a copy of the GNU General Public License
 *     along with Trivia Hack.  If not, see <http://www.gnu.org/licenses/>.
 *
 *
 *     Unless required by applicable law or agreed to in writing, software
 *     distributed under the License is distributed on an "AS IS" BASIS,
 *     WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 *     See the License for the specific language governing permissions and
 *     limitations under the License.
 *
 *
 */

package ai.loko.hk.ui.activities;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.os.AsyncTask;
import android.os.Bundle;
import android.preference.EditTextPreference;
import android.preference.ListPreference;
import android.preference.Preference;
import android.preference.PreferenceFragment;
import android.preference.SwitchPreference;
import android.view.MenuItem;

import androidx.appcompat.app.ActionBar;

import java.io.IOException;

import ai.loko.hk.ui.MainActivity;
import ai.loko.hk.ui.ocr.TesseractImageTextReader;
import ai.loko.hk.ui.utils.Logger;
import cn.pedant.SweetAlert.SweetAlertDialog;
import ui.R;

public class SettingsActivity extends AppCompatPreferenceActivity {

    private static boolean isXLargeTablet(Context context) {
        return (context.getResources().getConfiguration().screenLayout
                & Configuration.SCREENLAYOUT_SIZE_MASK) >= Configuration.SCREENLAYOUT_SIZE_XLARGE;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setupActionBar();
        getFragmentManager().beginTransaction().replace(android.R.id.content, new MainPreferenceFragment()).commit();
    }

    private void setupActionBar() {
        ActionBar actionBar = getSupportActionBar();
        if (actionBar != null) {
            // Show the Up button in the action bar.
            actionBar.setDisplayHomeAsUpEnabled(true);
        }
    }

    @Override
    public boolean onIsMultiPane() {
        return isXLargeTablet(this);
    }

    protected boolean isValidFragment(String fragmentName) {
        return PreferenceFragment.class.getName().equals(fragmentName)
                || MainPreferenceFragment.class.getName().equals(fragmentName);

    }

    @Override
    protected void onStop() {
        super.onStop();
        finish();
    }

    /** Downloads the data for Tesseract. The setting changes only if that works. */
    private static class DownloadTask extends AsyncTask<String, Void, Boolean> {

        private final Preference preference;
        private final Object value;
        private final SweetAlertDialog dialog;

        DownloadTask(Preference preference, Object value) {
            this.preference = preference;
            this.value = value;
            dialog = new SweetAlertDialog(preference.getContext(), SweetAlertDialog.PROGRESS_TYPE);
        }

        @Override
        protected void onPreExecute() {
            dialog.setTitleText(R.string.download_language_data_please_wait).setCancelable(false);
            dialog.show();
        }

        @Override
        protected Boolean doInBackground(String... typeAndLanguage) {
            try {
                TesseractImageTextReader.downloadData(typeAndLanguage[0], typeAndLanguage[1]);
                return true;
            } catch (IOException e) {
                Logger.logException(e);
                return false;
            }
        }

        @Override
        protected void onPostExecute(Boolean success) {
            if (success) {
                if (preference instanceof ListPreference) {
                    ((ListPreference) preference).setValue((String) value);
                } else {
                    ((SwitchPreference) preference).setChecked(true);
                }
                dialog.setTitleText(R.string.download_finished).changeAlertType(SweetAlertDialog.SUCCESS_TYPE);
            } else {
                dialog.setTitleText(R.string.download_failed)
                        .setContentText(dialog.getContext().getString(R.string.download_failed_detail))
                        .changeAlertType(SweetAlertDialog.ERROR_TYPE);
            }
        }
    }

    public static class MainPreferenceFragment extends PreferenceFragment {
        @Override
        public void onCreate(Bundle savedInstanceState) {
            super.onCreate(savedInstanceState);
            addPreferencesFromResource(R.xml.pref_main);
            setHasOptionsMenu(true);

            EditTextPreference customUrl = (EditTextPreference) findPreference(getString(R.string.custom_search_engine_url));
            customUrl.setSummary(customUrl.getText());
            customUrl.setOnPreferenceChangeListener((preference, value) -> {
                preference.setSummary((String) value);
                return true;
            });

            for (int key : new int[]{R.string.tesseract_key, R.string.tess_training_data_source, R.string.language_for_tesseract}) {
                findPreference(getString(key)).setOnPreferenceChangeListener(this::onTesseractChange);
            }
        }

        /** Accepts the new value if its data is there, otherwise downloads the data first. */
        private boolean onTesseractChange(Preference preference, Object value) {
            if (value.equals(false)) return true; // switched off
            SharedPreferences prefs = preference.getSharedPreferences();
            String typeKey = getString(R.string.tess_training_data_source);
            String languageKey = getString(R.string.language_for_tesseract);
            String type = preference.getKey().equals(typeKey) ? (String) value : prefs.getString(typeKey, "fast");
            String language = preference.getKey().equals(languageKey) ? (String) value : prefs.getString(languageKey, "eng");
            if (TesseractImageTextReader.dataFile(type, language).exists()) return true;

            new DownloadTask(preference, value).executeOnExecutor(AsyncTask.THREAD_POOL_EXECUTOR, type, language);
            return false;
        }

        @Override
        public boolean onOptionsItemSelected(MenuItem item) {
            int id = item.getItemId();
            if (id == android.R.id.home) {
                startActivity(new Intent(getActivity(), MainActivity.class));
                return true;
            }
            return super.onOptionsItemSelected(item);
        }
    }
}
