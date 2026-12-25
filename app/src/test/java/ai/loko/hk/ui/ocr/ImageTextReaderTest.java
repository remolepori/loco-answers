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
import android.graphics.Point;
import android.graphics.Rect;

import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.mlkit.common.MlKitException;
import com.google.mlkit.common.sdkinternal.MlKitContext;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.Text;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.TextRecognizer;
import com.google.mlkit.vision.text.TextRecognizerOptionsInterface;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.Implementation;
import org.robolectric.annotation.Implements;
import org.robolectric.util.ReflectionHelpers;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.FutureTask;

import ai.loko.hk.ui.data.Data;

import static org.junit.Assert.assertEquals;

@RunWith(RobolectricTestRunner.class)
@Config(shadows = ImageTextReaderTest.FakeMlKit.class)
public class ImageTextReaderTest {

    @Before
    public void setUp() {
        MlKitContext.initializeIfNeeded(RuntimeEnvironment.getApplication()); // Android does it when the app starts
    }

    /** With an empty line at every gap. */
    @Test
    public void linesComeFromTopToBottom() throws Exception {
        // The last block is the highest one, and two lines are side by side.
        FakeMlKit.answer = Tasks.forResult(new Text("", Arrays.asList(
                block(line("Mars", 200, 80), line("Pluto", 0, 110)),
                block(line("Venus", 0, 80)),
                block(line("Which", 0, 10), line("planet?", 30, 35)))));
        ImageTextReader reader = new ImageTextReader();
        assertEquals(Arrays.asList("Which", "planet?", "", "Venus", "", "Mars", "", "Pluto"), read(reader));

        Data.FAST_MODE_FOR_OCR = true;
        try {
            assertEquals(Arrays.asList("Mars", "", "Pluto", "", "Venus", "", "Which", "planet?"), read(reader));
        } finally {
            Data.FAST_MODE_FOR_OCR = false;
        }

        reader.close(); // the user can close the window between the screenshot and the reading
        assertEquals(Collections.emptyList(), read(reader));
    }

    @Test
    public void failureGivesNoLines() throws Exception {
        FakeMlKit.answer = Tasks.forException(new MlKitException("broken", MlKitException.INTERNAL));
        assertEquals(Collections.emptyList(), read(new ImageTextReader()));
    }

    /** Like in the app, because nobody may wait on the main thread. */
    private static List<String> read(ImageTextReader reader) throws Exception {
        Bitmap image = Bitmap.createBitmap(300, 100, Bitmap.Config.ARGB_8888);
        FutureTask<List<String>> task = new FutureTask<>((Callable<List<String>>) () -> reader.read(image));
        new Thread(task).start();
        return task.get();
    }

    private static Text.TextBlock block(Text.Line... lines) {
        return new Text.TextBlock("", new Rect(), Collections.<Point>emptyList(), "en", null, Arrays.asList(lines));
    }

    private static Text.Line line(String text, int left, int top) {
        Rect box = new Rect(left, top, left + 90, top + 20);
        return new Text.Line(text, box, Collections.<Point>emptyList(), "en", null, Collections.emptyList(), 1, 0);
    }

    /** The real one needs its native code. */
    @Implements(TextRecognition.class)
    public static class FakeMlKit {
        static Task<Text> answer;

        @Implementation
        protected static TextRecognizer getClient(TextRecognizerOptionsInterface options) {
            return ReflectionHelpers.createDelegatingProxy(TextRecognizer.class, new Object() {
                public Task<Text> process(InputImage image) {
                    return answer;
                }
            });
        }
    }
}
