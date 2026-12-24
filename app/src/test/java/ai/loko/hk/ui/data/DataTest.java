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

package ai.loko.hk.ui.data;

import android.app.Application;
import android.content.ComponentName;
import android.content.SharedPreferences;
import android.preference.PreferenceManager;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;

import ai.loko.hk.ui.Accessibility;
import ui.R;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

@RunWith(RobolectricTestRunner.class)
public class DataTest {

    private final Application app = RuntimeEnvironment.getApplication();
    private final SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(app);

    @Test
    public void screenshotsAreNotSavedByDefault() {
        Data.load(app); // the user never opened the settings
        assertFalse(Data.IMAGE_LOGS_STORAGE);
        PreferenceManager.setDefaultValues(app, R.xml.pref_main, true);
        Data.load(app);
        assertFalse(Data.IMAGE_LOGS_STORAGE);
    }

    @Test
    public void searchEngineIsKnownFromTheStart() {
        prefs.edit().putString(app.getString(R.string.search_engine_key), "https://example.com/?q=").commit();
        app.onCreate();
        assertEquals("https://example.com/?q=", Data.BASE_SEARCH_URL);
    }

    @Test
    public void customSearchEngineWins() {
        prefs.edit().putString(app.getString(R.string.search_engine_key), "https://example.com/?q=")
                .putString(app.getString(R.string.custom_search_engine_url), "https://custom.example/?q=")
                .putBoolean(app.getString(R.string.custom_search_engine), true).commit();
        Data.load(app);
        assertEquals("https://custom.example/?q=", Data.BASE_SEARCH_URL);
    }

    /** Another process would not see the settings in {@link Data}. */
    @Test
    public void accessibilityRunsInTheSameProcess() throws Exception {
        assertEquals(app.getPackageName(), app.getPackageManager()
                .getServiceInfo(new ComponentName(app, Accessibility.class), 0).processName);
    }
}
