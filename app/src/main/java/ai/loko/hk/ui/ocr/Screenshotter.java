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
import android.graphics.PixelFormat;
import android.graphics.Point;
import android.hardware.display.DisplayManager;
import android.hardware.display.VirtualDisplay;
import android.media.Image;
import android.media.ImageReader;
import android.media.projection.MediaProjection;
import android.view.WindowManager;

import ai.loko.hk.ui.utils.Logger;

public class Screenshotter implements ImageReader.OnImageAvailableListener {

    private final Context context;
    private final ScreenshotCallback callback;
    private VirtualDisplay virtualDisplay;
    private ImageReader imageReader;
    private MediaProjection mediaProjection;

    public Screenshotter(Context context, ScreenshotCallback callback) {
        this.context = context;
        this.callback = callback;
    }

    /** Takes one screenshot in the full resolution of the screen, like a screenshot of the system. */
    public void takeScreenshot() {
        tearDown(); // the last screenshot may never have arrived
        try {
            Point size = new Point();
            ((WindowManager) context.getSystemService(Context.WINDOW_SERVICE)).getDefaultDisplay().getRealSize(size);
            mediaProjection = MediaProjectionHelper.getMediaProjection(context);
            imageReader = ImageReader.newInstance(size.x, size.y, PixelFormat.RGBA_8888, 1);
            virtualDisplay = mediaProjection.createVirtualDisplay(
                    "Screenshotter",
                    size.x, size.y, 50,
                    DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                    imageReader.getSurface(),
                    null,
                    null);
            imageReader.setOnImageAvailableListener(this, null);
        } catch (Exception e) {
            Logger.logException(e);
            tearDown();
            callback.onScreenshot(null);
        }
    }

    @Override
    public void onImageAvailable(ImageReader reader) {
        if (reader != imageReader) return; // a late image of a finished screenshot
        Image image = reader.acquireLatestImage();
        if (image == null) return;

        Image.Plane plane = image.getPlanes()[0];
        // The rows of the buffer can be longer than the image.
        Bitmap bitmap = Bitmap.createBitmap(plane.getRowStride() / plane.getPixelStride(), image.getHeight(), Bitmap.Config.ARGB_8888);
        bitmap.copyPixelsFromBuffer(plane.getBuffer().rewind());
        image.close();
        tearDown();
        callback.onScreenshot(bitmap);
    }

    private void tearDown() {
        if (virtualDisplay != null) virtualDisplay.release();
        if (mediaProjection != null) mediaProjection.stop();
        if (imageReader != null) imageReader.close();
        virtualDisplay = null;
        mediaProjection = null;
        imageReader = null;
    }

    public interface ScreenshotCallback {
        /** @param bitmap null if the screenshot failed */
        void onScreenshot(Bitmap bitmap);
    }
}
