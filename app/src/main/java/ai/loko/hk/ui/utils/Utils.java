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

package ai.loko.hk.ui.utils;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.Paint;
import android.graphics.Rect;
import android.text.TextUtils;
import android.widget.TextView;

import java.io.File;
import java.io.FileOutputStream;
import java.io.FileWriter;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.Writer;
import java.util.Arrays;
import java.util.List;

public class Utils {

    static final int MAX_LOG_FILES = 50;

    /** Shows one label per option and marks the answer red. Without an answer (-1) nothing is marked. */
    public static void showAnswer(TextView[] views, String[] labels, int answer) {
        for (int i = 0; i < labels.length; i++) {
            views[i].setText(labels[i]);
            views[i].setTextColor(i == answer ? 0xFFCC0000 : Color.BLACK); // Color.RED is too bright for a grey window
        }
    }

    /** Cuts out the area, or returns the whole image if the area is empty or outside of it. */
    public static Bitmap crop(Bitmap image, Rect area) {
        Rect visible = new Rect(0, 0, image.getWidth(), image.getHeight());
        if (!visible.intersect(area)) return image;
        return Bitmap.createBitmap(image, visible.left, visible.top, visible.width(), visible.height());
    }

    public static Bitmap enlarge(Bitmap image) {
        return Bitmap.createScaledBitmap(image, image.getWidth() * 3 / 2, image.getHeight() * 3 / 2, true);
    }

    public static Bitmap convertToGrayscale(Bitmap bmpOriginal) {


        int width, height;
        height = bmpOriginal.getHeight();
        width = bmpOriginal.getWidth();

        Bitmap bmpGrayscale = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmpGrayscale);
        Paint paint = new Paint();
        ColorMatrix cm = new ColorMatrix();
        cm.setSaturation(0);
        ColorMatrixColorFilter f = new ColorMatrixColorFilter(cm);
        paint.setColorFilter(f);
        c.drawBitmap(bmpOriginal, 0, 0, paint);
        return bmpGrayscale;
    }

    /** Saves the whole stream, or leaves the file as it was if the stream breaks off. */
    public static void saveAtomically(InputStream in, File file) throws IOException {
        File partial = new File(file.getPath() + ".tmp");
        partial.getParentFile().mkdirs();
        try {
            try (OutputStream out = new FileOutputStream(partial)) {
                byte[] buffer = new byte[8192];
                int count;
                while ((count = in.read(buffer)) != -1) out.write(buffer, 0, count);
            }
            if (!partial.renameTo(file)) throw new IOException("Cannot save " + file);
        } finally {
            partial.delete(); // already gone if everything worked
        }
    }

    /** Saves what the text recognition has seen, to find errors. Only the newest files are kept. */
    public static void writeLog(File dir, Bitmap image, List<String> lines) {
        String name = Long.toString(System.currentTimeMillis());
        try (OutputStream picture = new FileOutputStream(new File(dir, name + ".jpg"));
             Writer text = new FileWriter(new File(dir, name + ".txt"))) {
            image.compress(Bitmap.CompressFormat.JPEG, 60, picture);
            text.write(TextUtils.join("\n", lines));
        } catch (IOException e) {
            Logger.logException(e);
        }

        File[] files = dir.listFiles();
        if (files == null) return;
        Arrays.sort(files); // the names start with the time
        for (int i = 0; i < files.length - MAX_LOG_FILES; i++) files[i].delete();
    }
}
