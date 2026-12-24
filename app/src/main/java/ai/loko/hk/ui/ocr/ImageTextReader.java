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

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Rect;
import android.util.SparseArray;

import com.google.android.gms.vision.Frame;
import com.google.android.gms.vision.text.Text;
import com.google.android.gms.vision.text.TextBlock;
import com.google.android.gms.vision.text.TextRecognizer;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import ai.loko.hk.ui.data.Data;

/** Text recognition with Google Vision. */
public class ImageTextReader implements TextReader {

    private final TextRecognizer textRecognizer;

    public ImageTextReader(Context context) {
        textRecognizer = new TextRecognizer.Builder(context).build();
    }

    @Override
    public boolean isReady() {
        return textRecognizer.isOperational();
    }

    @Override
    public synchronized List<String> read(Bitmap image) {
        SparseArray<TextBlock> blocks = textRecognizer.detect(new Frame.Builder().setBitmap(image).build());
        List<Text> lines = new ArrayList<>();
        for (int i = 0; i < blocks.size(); i++) lines.addAll(blocks.valueAt(i).getComponents());

        if (!Data.FAST_MODE_FOR_OCR) {
            Collections.sort(lines, (t1, t2) -> {
                Rect box1 = t1.getBoundingBox(), box2 = t2.getBoundingBox();
                return box1.top != box2.top ? box1.top - box2.top : box1.left - box2.left;
            });
        }

        List<String> result = new ArrayList<>();
        for (Text line : lines) {
            if (line.getValue() != null) result.add(line.getValue());
        }
        return result;
    }

    @Override
    public synchronized void close() {
        textRecognizer.release();
    }
}
