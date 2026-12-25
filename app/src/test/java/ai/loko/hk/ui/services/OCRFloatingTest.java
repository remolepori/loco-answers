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

package ai.loko.hk.ui.services;

import android.app.Application;
import android.app.Notification;
import android.app.NotificationManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;

import androidx.core.graphics.ColorUtils;

import com.googlecode.tesseract.android.TessBaseAPI;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.android.controller.ServiceController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.Implementation;
import org.robolectric.annotation.Implements;
import org.robolectric.shadow.api.Shadow;
import org.robolectric.shadows.ShadowDisplay;
import org.robolectric.shadows.ShadowPausedAsyncTask;
import org.robolectric.shadows.ShadowWindowManagerImpl;
import org.robolectric.util.ReflectionHelpers;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import ai.loko.hk.ui.answers.Engine;
import ai.loko.hk.ui.data.Data;
import ai.loko.hk.ui.ocr.ImageTextReader;
import ai.loko.hk.ui.ocr.ImageTextReaderTest;
import ai.loko.hk.ui.ocr.Points;
import ai.loko.hk.ui.ocr.ScreenshotterTest;
import ai.loko.hk.ui.ocr.TesseractImageTextReader;
import ai.loko.hk.ui.ocr.TextReader;
import ai.loko.hk.ui.utils.Utils;
import ui.R;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import static org.robolectric.Shadows.shadowOf;

@RunWith(RobolectricTestRunner.class)
@Config(shadows = {ScreenshotterTest.FakeHelper.class, ScreenshotterTest.FakeProjection.class, ScreenshotterTest.FakeDisplay.class,
        ImageTextReaderTest.FakeMlKit.class})
public class OCRFloatingTest {

    @Test
    public void showsAsManyOptionsAsAskedFor() {
        for (int count : new int[]{3, 4}) {
            ServiceController<OCRFloating> service = Robolectric.buildService(OCRFloating.class,
                    new Intent().putExtra(OCRFloating.EXTRA_OPTION_COUNT, count)).create().startCommand(0, 1);
            assertEquals(count, OCRFloating.runningOptionCount);

            WindowManager windows = (WindowManager) service.get().getSystemService(Context.WINDOW_SERVICE);
            View overlay = Shadow.<ShadowWindowManagerImpl>extract(windows).getViews().get(0);
            assertEquals(count == 4 ? View.VISIBLE : View.GONE, overlay.findViewById(R.id.rowD).getVisibility());

            assertNotNull(ScreenshotterTest.FakeProjection.listener);
            service.destroy();
            assertEquals(0, OCRFloating.runningOptionCount);
            assertNull(ScreenshotterTest.FakeProjection.listener); // nobody watches the screen any more
        }
    }

    /** The window is in the screenshot too. On the question it hides text, and its own text is read. */
    @Test
    public void startsBelowTheQuestionIfThereIsRoom() {
        int screen = RuntimeEnvironment.getApplication().getResources().getDisplayMetrics().heightPixels;
        Overlay service = start(3, 120);
        WindowManager.LayoutParams place = (WindowManager.LayoutParams) service.window.getLayoutParams();
        assertEquals(120, place.y);
        assertTrue((place.flags & WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN) != 0); // or the status bar is added

        int lastPlace = screen - service.window.getMeasuredHeight();
        assertEquals(lastPlace, startPlace(3, lastPlace));
        assertEquals(100, startPlace(3, lastPlace + 1));
        assertEquals(100, startPlace(4, lastPlace)); // one line more
    }

    /** The area for apps is smaller by the status bar, the whole screen is larger by the navigation bar. */
    @Test
    public void usesTheRoomDownToTheNavigationBar() {
        int apps = RuntimeEnvironment.getApplication().getResources().getDisplayMetrics().heightPixels;
        ShadowDisplay display = shadowOf(ShadowDisplay.getDefaultDisplay());
        display.setHeight(apps + 50);
        display.setRealHeight(apps + 100);

        int lastPlace = apps + 50 - start(3, 120).window.getHeight();
        assertEquals(lastPlace, startPlace(3, lastPlace));
        assertEquals(100, startPlace(3, lastPlace + 1));
    }

    private static int startPlace(int optionCount, int bottomOfQuestion) {
        return ((WindowManager.LayoutParams) start(optionCount, bottomOfQuestion).window.getLayoutParams()).y;
    }

    private static Overlay start(int optionCount, int bottomOfQuestion) {
        Points.Y2 = bottomOfQuestion;
        try {
            return Robolectric.buildService(OCRFloating.class, new Intent().putExtra(OCRFloating.EXTRA_OPTION_COUNT, optionCount))
                    .create().startCommand(0, 1).get();
        } finally {
            Points.Y2 = 0;
        }
    }

    @Test
    @Config(shadows = {ScreenshotterTest.FakeImage.class, FakeEngine.class})
    public void readsALargerImageIfAnOptionIsMissing() {
        String missing = "How many?|6|7", complete = "How many?|6|0|7";
        String[] texts = {missing, missing, complete, missing, complete, complete};
        List<Bitmap> images = new ArrayList<>();
        OCRFloating service = Robolectric.buildService(OCRFloating.class, new Intent()).create().get();
        ReflectionHelpers.setField(service, "textReader", new TextReader() {
            @Override
            public boolean isReady() {
                return true;
            }

            @Override
            public List<String> read(Bitmap image) {
                images.add(image);
                return Arrays.asList(texts[images.size() - 1].split("\\|"));
            }

            @Override
            public void close() {
            }
        });
        ShadowPausedAsyncTask.overrideExecutor(Runnable::run);
        for (int read : new int[]{3, 5, 6}) { // only as often as necessary
            service.getAnswer.performClick();
            ScreenshotterTest.FakeDisplay.draw();
            assertEquals(read, images.size());
            assertEquals("0", service.options[1].getText());
        }
        int width = images.get(0).getWidth(), height = images.get(0).getHeight();
        assertEquals(width * 3 / 2, images.get(1).getWidth());
        assertEquals(height * 3 / 2, images.get(1).getHeight());
        assertEquals(width * 3 / 2, images.get(2).getWidth());
        assertEquals(height * 3 / 2 * 3 / 2, images.get(2).getHeight());
    }

    /** Without the internet. */
    @Implements(Engine.class)
    public static class FakeEngine {
        @Implementation
        protected int search() {
            return 1;
        }
    }

    /** On every quiz app, so nothing may shine through the window. */
    @Test
    public void answerStandsOut() {
        Overlay service = start(3, 0);
        Utils.showAnswer(service.options, new String[]{"venus", "mars", "pluto"}, 1);
        int background = ((ColorDrawable) service.window.findViewById(R.id.head).getBackground()).getColor();
        assertEquals(255, Color.alpha(background));
        // 4.5 is the least for people with weak eyes.
        assertTrue(ColorUtils.calculateContrast(service.options[1].getCurrentTextColor(), background) >= 4.5);
        assertEquals(Color.BLACK, service.options[0].getCurrentTextColor());
    }

    /** The notification about an error is the only way to the list of errors. */
    @Test
    public void stoppingRemovesOnlyTheOwnNotification() {
        Application app = RuntimeEnvironment.getApplication();
        NotificationManager notifications = app.getSystemService(NotificationManager.class);
        notifications.notify(1, new Notification.Builder(app, "stop").build());
        ServiceController<?> first = Robolectric.buildService(OCRFloating.class, new Intent()).create();
        ServiceController<?> second = Robolectric.buildService(Floating.class, new Intent()).create();
        assertEquals(3, shadowOf(notifications).size());
        first.destroy();
        assertEquals(2, shadowOf(notifications).size());
        second.destroy();
        assertEquals(1, shadowOf(notifications).size());
    }

    @Test
    public void bothWindowsFollowTheFingerAndCloseFromTheNotification() throws Exception {
        for (Class<? extends Overlay> overlay : Arrays.asList(OCRFloating.class, Floating.class)) {
            Overlay service = Robolectric.buildService(overlay, new Intent()).create().get();
            for (int[] touch : new int[][]{{MotionEvent.ACTION_DOWN, 10, 20}, {MotionEvent.ACTION_MOVE, 40, 90}}) {
                service.window.findViewById(R.id.head).dispatchTouchEvent(MotionEvent.obtain(0, 0, touch[0], touch[1], touch[2], 0));
            }
            WindowManager.LayoutParams place = (WindowManager.LayoutParams) service.window.getLayoutParams();
            assertEquals("30 170", place.x + " " + place.y); // it starts at 0 100

            Notification own = shadowOf(service.getSystemService(NotificationManager.class)).getAllNotifications().get(0);
            Intent stop = shadowOf(own.contentIntent).getSavedIntent();
            assertEquals(overlay.getName(), stop.getComponent().getClassName());
            service.onStartCommand(stop, 0, 2);
            assertTrue(shadowOf(service).isStoppedBySelf());
            service.onDestroy();
        }
    }

    @Test
    @Config(shadows = FakeTesseract.class)
    public void followsTheSettingsWhileItRuns() {
        OCRFloating service = Robolectric.buildService(OCRFloating.class, new Intent()).create().get();
        TextReader google = ReflectionHelpers.getField(service, "textReader");
        assertEquals(ImageTextReader.class, google.getClass());

        Data.IS_TESSERACT_OCR_USE = true;
        try {
            service.getAnswer.performClick();
            TextReader tesseract = ReflectionHelpers.getField(service, "textReader");
            assertEquals(TesseractImageTextReader.class, tesseract.getClass());

            service.getAnswer.performClick();
            assertSame(tesseract, ReflectionHelpers.getField(service, "textReader"));
        } finally {
            Data.IS_TESSERACT_OCR_USE = false;
        }
    }

    /** The real one needs its native code. */
    @Implements(TessBaseAPI.class)
    public static class FakeTesseract {
        @Implementation
        protected static void __staticInitializer__() {
        }

        @Implementation
        protected void __constructor__() {
        }

        @Implementation
        protected boolean init(String path, String language) {
            return true;
        }

        @Implementation
        protected void setPageSegMode(int mode) {
        }
    }
}
