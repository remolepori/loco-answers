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
import android.hardware.display.VirtualDisplay;
import android.media.projection.MediaProjection;
import android.os.Handler;
import android.view.Surface;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.Implementation;
import org.robolectric.annotation.Implements;
import org.robolectric.shadow.api.Shadow;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

@RunWith(RobolectricTestRunner.class)
@Config(shadows = {ScreenshotterTest.FakeHelper.class, ScreenshotterTest.FakeProjection.class, ScreenshotterTest.FakeDisplay.class})
public class ScreenshotterTest {

    private final List<Bitmap> results = new ArrayList<>();
    private Screenshotter screenshotter;

    @Before
    public void setUp() {
        FakeHelper.opened = 0;
        FakeHelper.refuse = false;
        screenshotter = new Screenshotter(RuntimeEnvironment.getApplication(), results::add);
    }

    /** Android 14 asks the user again if the app opens a second one. */
    @Test
    public void oneProjectionServesAllScreenshots() {
        assertEquals(1, FakeHelper.opened); // at once, the permission expires after five minutes
        screenshotter.takeScreenshot();
        screenshotter.takeScreenshot();
        assertNotNull(FakeDisplay.surface);
        assertEquals(1, FakeHelper.opened);

        screenshotter.close();
        assertNull(FakeDisplay.surface);
        assertNull(FakeProjection.listener);
        assertEquals(Collections.emptyList(), results);
    }

    @Test
    public void reportsAnEndFromOutsideAndOpensAgain() {
        FakeProjection.listener.onStop();
        assertEquals(Collections.emptyList(), results); // nobody waits for a screenshot

        screenshotter.takeScreenshot();
        assertEquals(2, FakeHelper.opened);
        FakeProjection.listener.onStop();
        assertEquals(Collections.singletonList(null), results);
    }

    @Test
    public void reportsARefusalAndTriesAgain() {
        FakeHelper.refuse = true;
        screenshotter = new Screenshotter(RuntimeEnvironment.getApplication(), results::add);
        screenshotter.takeScreenshot();
        assertEquals(Collections.singletonList(null), results);

        FakeHelper.refuse = false;
        screenshotter.takeScreenshot();
        assertNotNull(FakeDisplay.surface);
        assertEquals(1, results.size());
    }

    @Implements(MediaProjectionHelper.class)
    public static class FakeHelper {
        static int opened;
        static boolean refuse;

        @Implementation
        protected static MediaProjection getMediaProjection(Context context) {
            if (refuse) throw new SecurityException("no permission");
            opened++;
            return Shadow.newInstanceOf(MediaProjection.class);
        }
    }

    @Implements(MediaProjection.class)
    public static class FakeProjection {
        /** Null if no projection is open. */
        public static MediaProjection.Callback listener;

        @Implementation
        protected void registerCallback(MediaProjection.Callback callback, Handler handler) {
            listener = callback;
        }

        @Implementation
        protected void unregisterCallback(MediaProjection.Callback callback) {
            listener = null;
        }

        @Implementation
        protected VirtualDisplay createVirtualDisplay(String name, int width, int height, int dpi, int flags,
                                                      Surface surface, VirtualDisplay.Callback callback, Handler handler) {
            return Shadow.newInstanceOf(VirtualDisplay.class);
        }

        @Implementation
        protected void stop() {
        }
    }

    @Implements(VirtualDisplay.class)
    public static class FakeDisplay {
        static Surface surface;

        @Implementation
        protected void resize(int width, int height, int dpi) {
        }

        @Implementation
        protected void setSurface(Surface newSurface) {
            surface = newSurface;
        }

        @Implementation
        protected void release() {
        }
    }
}
