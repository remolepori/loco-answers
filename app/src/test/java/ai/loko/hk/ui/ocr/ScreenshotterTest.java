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
import android.media.Image;
import android.media.projection.MediaProjection;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.Surface;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.Implementation;
import org.robolectric.annotation.Implements;
import org.robolectric.annotation.RealObject;
import org.robolectric.shadow.api.Shadow;
import org.robolectric.shadows.ShadowImageReader;
import org.robolectric.util.ReflectionHelpers;
import org.robolectric.util.ReflectionHelpers.ClassParameter;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.robolectric.Shadows.shadowOf;

@RunWith(RobolectricTestRunner.class)
@Config(shadows = {ScreenshotterTest.FakeHelper.class, ScreenshotterTest.FakeProjection.class,
        ScreenshotterTest.FakeDisplay.class, ScreenshotterTest.FakeImage.class})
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
        for (int count = 1; count <= 2; count++) {
            screenshotter.takeScreenshot();
            FakeDisplay.draw();
            assertEquals(count, results.size());
            assertEquals(FakeDisplay.width, results.get(0).getWidth());
            assertNull(FakeDisplay.surface); // no work for the phone between two questions
        }
        assertEquals(1, FakeHelper.opened);

        screenshotter.close();
        assertNull(FakeProjection.listener);
    }

    @Test
    public void survivesTheEndOfTheProjectionItReplaces() {
        screenshotter.takeScreenshot();
        FakeProjection.listener.onStop();
        FakeDisplay.draw();
        assertNotNull(results.get(0));

        screenshotter.takeScreenshot();
        screenshotter.takeScreenshot(); // a double tap, faster than the image
        assertEquals(1, FakeHelper.opened);
    }

    /** Android 14 can ask the user, who taps "Cancel" before the two seconds are over. */
    @Test
    public void opensAgainIfTheFirstImageNeverArrives() {
        screenshotter.takeScreenshot();
        FakeProjection.listener.onStop();
        screenshotter.takeScreenshot();
        screenshotter.takeScreenshot(); // a double tap again
        assertEquals(2, FakeHelper.opened);
        FakeDisplay.draw();
        assertNotNull(results.get(0));
    }

    @Test
    public void reportsAnEndFromOutsideAndOpensAgain() {
        SystemClock.sleep(3_000);
        FakeProjection.listener.onStop();
        assertEquals(Collections.emptyList(), results); // nobody waits for a screenshot

        screenshotter.takeScreenshot();
        assertEquals(2, FakeHelper.opened);
        SystemClock.sleep(3_000);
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
        }

        @Implementation
        protected VirtualDisplay createVirtualDisplay(String name, int width, int height, int dpi, int flags,
                                                      Surface surface, VirtualDisplay.Callback callback, Handler handler) {
            return Shadow.newInstanceOf(VirtualDisplay.class);
        }

        @Implementation
        protected void stop() {
            listener = null;
        }
    }

    @Implements(VirtualDisplay.class)
    public static class FakeDisplay {
        static Surface surface;
        static int width;

        public static void draw() {
            surface.unlockCanvasAndPost(surface.lockCanvas(null));
            shadowOf(Looper.getMainLooper()).idle();
        }

        @Implementation
        protected void resize(int newWidth, int height, int dpi) {
            width = newWidth;
        }

        @Implementation
        protected void setSurface(Surface newSurface) {
            surface = newSurface;
        }

        @Implementation
        protected void release() {
        }
    }

    /** The images of Robolectric have no content. */
    @Implements(className = "android.media.ImageReader$SurfaceImage")
    public static class FakeImage extends ShadowImageReader.ShadowSurfaceImage {
        @RealObject
        private Image image;

        @Implementation
        protected Image.Plane[] getPlanes() throws ClassNotFoundException {
            int rowStride = 4 * getWidth();
            return new Image.Plane[]{(Image.Plane) ReflectionHelpers.callConstructor(
                    Class.forName("android.media.ImageReader$SurfaceImage$SurfacePlane"),
                    ClassParameter.from(image.getClass(), image),
                    ClassParameter.from(int.class, rowStride),
                    ClassParameter.from(int.class, 4),
                    ClassParameter.from(ByteBuffer.class, ByteBuffer.allocate(rowStride * getHeight())))};
        }
    }
}
