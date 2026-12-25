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
import android.graphics.Rect;

import com.google.android.gms.tasks.Tasks;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.Text;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.TextRecognizer;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ExecutionException;

import ai.loko.hk.ui.data.Data;
import ai.loko.hk.ui.utils.Logger;

/** Text recognition with Google ML Kit. Its data is a part of the app, and it only knows Latin letters. */
public class ImageTextReader implements TextReader {

    private final TextRecognizer textRecognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);
    private boolean closed;

    @Override
    public boolean isReady() {
        return true;
    }

    @Override
    public synchronized List<String> read(Bitmap image) {
        if (closed) return Collections.emptyList(); // ML Kit would fail, and the user would get an error report
        List<Text.Line> lines = new ArrayList<>();
        try {
            Text text = Tasks.await(textRecognizer.process(InputImage.fromBitmap(image, 0)));
            for (Text.TextBlock block : text.getTextBlocks()) lines.addAll(block.getLines());
        } catch (ExecutionException | InterruptedException e) {
            Logger.logException(e);
        }

        if (!Data.FAST_MODE_FOR_OCR) {
            Collections.sort(lines, (t1, t2) -> {
                Rect box1 = t1.getBoundingBox(), box2 = t2.getBoundingBox();
                return box1.top != box2.top ? box1.top - box2.top : box1.left - box2.left;
            });
        }

        List<String> result = new ArrayList<>();
        Rect above = null;
        for (Text.Line line : lines) {
            Rect box = line.getBoundingBox();
            if (above != null && !isNextLine(above, box)) result.add("");
            result.add(line.getText());
            above = box;
        }
        return result;
    }

    /**
     * @return true if the box is directly below the other one and continues its text. In pictures of quiz apps such
     * lines were up to 0.8 of their height apart, the lines of two buttons at least 1.9
     */
    private static boolean isNextLine(Rect above, Rect box) {
        return box.left < above.right && above.left < box.right
                && box.top > above.centerY() && box.top - above.bottom < box.height() * 1.25;
    }

    @Override
    public synchronized void close() {
        closed = true;
        textRecognizer.close();
    }
}
