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

package ai.loko.hk.ui.ocr;

import android.graphics.Bitmap;

import com.googlecode.tesseract.android.TessBaseAPI;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import ai.loko.hk.ui.utils.Logger;

/** Text recognition with Tesseract. */
public class TesseractImageTextReader implements TextReader {

    private final TessBaseAPI api = new TessBaseAPI();
    private boolean ready;

    public TesseractImageTextReader(String path, String language) {
        try {
            ready = api.init(path, language);
            if (ready) api.setPageSegMode(TessBaseAPI.PageSegMode.PSM_AUTO_OSD);
        } catch (IllegalArgumentException e) { // the folder does not exist
            Logger.logException(e);
        }
    }

    @Override
    public synchronized boolean isReady() {
        return ready;
    }

    @Override
    public synchronized List<String> read(Bitmap image) {
        if (!ready) return Collections.emptyList();
        api.setImage(image);
        String text = api.getUTF8Text();
        return text == null ? Collections.<String>emptyList() : Arrays.asList(text.split("\n"));
    }

    @Override
    public synchronized void close() {
        ready = false;
        api.recycle();
    }
}
