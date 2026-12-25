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

import android.content.Context;
import android.content.SharedPreferences;
import android.preference.PreferenceManager;

import java.util.Arrays;
import java.util.List;

import ui.R;

/** The settings of the user, see {@link #load}. */
public class Data {
    public static final String USER_AGENT = System.getProperty("http.agent");

    // Google only sends a script to an app. Startpage, Yandex and Ecosia block it.
    // shortcut: DuckDuckGo refuses many questions in a short time, and Bing often finds only the first word.
    // If too many questions stay without an answer, use a search API with a key.
    public static final String DEFAULT_SEARCH_URL = "https://html.duckduckgo.com/html/?q=";
    public static final String FALLBACK_SEARCH_ENGINE = "https://www.bing.com/search?q=";

    public static String BASE_SEARCH_URL = DEFAULT_SEARCH_URL;
    public static boolean GRAYSCALE_IAMGE_FOR_OCR = false;
    public static boolean ENLARGE_IMAGE_FOR_OCR = false;
    public static boolean IMAGE_LOGS_STORAGE = false;
    public static boolean IS_TESSERACT_OCR_USE = false;
    public static String TESSERACT_LANGUAGE = "eng";
    public static boolean FAST_MODE_FOR_OCR = false;
    public static String TESSERACT_DATA = "fast";

    /** Reads the settings. Called at app start and when the user comes back from the settings. */
    public static void load(Context context) {
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
        String engineKey = context.getString(R.string.search_engine_key);
        List<String> engines = Arrays.asList(context.getResources().getStringArray(R.array.list_preference_url_list));
        if (!engines.contains(prefs.getString(engineKey, DEFAULT_SEARCH_URL))) {
            prefs.edit().remove(engineKey).apply(); // an older version offered engines that refuse every search
        }
        boolean customEngine = prefs.getBoolean(context.getString(R.string.custom_search_engine), false);
        BASE_SEARCH_URL = prefs.getString(
                customEngine ? context.getString(R.string.custom_search_engine_url) : engineKey, DEFAULT_SEARCH_URL);
        GRAYSCALE_IAMGE_FOR_OCR = prefs.getBoolean(context.getString(R.string.grayscale_image_ocr), false);
        ENLARGE_IMAGE_FOR_OCR = prefs.getBoolean(context.getString(R.string.enlarge_image_key), false);
        IMAGE_LOGS_STORAGE = prefs.getBoolean(context.getString(R.string.save_image_and_file_to_storage_key), false);
        IS_TESSERACT_OCR_USE = prefs.getBoolean(context.getString(R.string.tesseract_key), false);
        FAST_MODE_FOR_OCR = prefs.getBoolean(context.getString(R.string.fast_mode_key), false);
        TESSERACT_LANGUAGE = prefs.getString(context.getString(R.string.language_for_tesseract), "eng");
        TESSERACT_DATA = prefs.getString(context.getString(R.string.tess_training_data_source), "fast");
    }
}
