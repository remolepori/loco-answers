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
import android.graphics.Color;
import android.graphics.Rect;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.SequenceInputStream;
import java.nio.file.Files;
import java.util.Arrays;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

@RunWith(RobolectricTestRunner.class)
public class UtilsTest {

    @Rule
    public final TemporaryFolder folder = new TemporaryFolder();

    private final Bitmap screen = Bitmap.createBitmap(1080, 1920, Bitmap.Config.ARGB_8888);

    private static void assertSize(int width, int height, Bitmap image) {
        assertEquals(width + "x" + height, image.getWidth() + "x" + image.getHeight());
    }

    @Test
    public void cropCutsOutTheArea() {
        screen.setPixel(100, 200, Color.RED);
        Bitmap cropped = Utils.crop(screen, new Rect(100, 200, 500, 900));
        assertSize(400, 700, cropped);
        assertEquals(Color.RED, cropped.getPixel(0, 0));
    }

    @Test
    public void cropStaysInsideTheScreen() {
        assertSize(980, 120, Utils.crop(screen, new Rect(100, 1800, 2000, 3000)));
        assertSize(1080, 1920, Utils.crop(screen, new Rect(2000, 2000, 3000, 3000)));
        assertSize(1080, 1920, Utils.crop(screen, new Rect()));
    }

    @Test
    public void enlargeKeepsTheProportions() {
        assertSize(1620, 900, Utils.enlarge(Bitmap.createBitmap(1080, 600, Bitmap.Config.ARGB_8888)));
    }

    @Test
    public void onlyTheNewestLogsAreKept() throws IOException {
        for (int i = 0; i < 60; i++) folder.newFile("1000" + (10 + i) + ".txt");
        Utils.writeLog(folder.getRoot(), screen, Arrays.asList("question", "a", "b"));

        String[] files = folder.getRoot().list();
        Arrays.sort(files);
        assertEquals(Utils.MAX_LOG_FILES, files.length);
        assertEquals("100022.txt", files[0]);
        File newest = new File(folder.getRoot(), files[files.length - 1]);
        assertEquals(Arrays.asList("question", "a", "b"), Files.readAllLines(newest.toPath()));
    }

    @Test
    public void brokenDownloadKeepsTheOldFile() throws IOException {
        File file = new File(folder.getRoot(), "tessdata/eng.traineddata");
        Utils.saveAtomically(new ByteArrayInputStream("old".getBytes()), file);
        InputStream broken = new SequenceInputStream(new ByteArrayInputStream("half".getBytes()), new InputStream() {
            @Override
            public int read() throws IOException {
                throw new IOException("connection lost");
            }
        });

        assertThrows(IOException.class, () -> Utils.saveAtomically(broken, file));
        assertEquals(Arrays.asList("old"), Files.readAllLines(file.toPath()));
        assertArrayEquals(new String[]{"eng.traineddata"}, file.getParentFile().list());
    }
}
