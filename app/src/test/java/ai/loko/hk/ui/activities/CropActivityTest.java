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

package ai.loko.hk.ui.activities;

import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Bitmap;

import com.canhub.cropper.CropImageView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.shadows.ShadowDialog;

import ai.loko.hk.ui.constants.Constant;
import ui.R;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.robolectric.Shadows.shadowOf;

@RunWith(RobolectricTestRunner.class)
public class CropActivityTest {

    private final CropActivity activity = Robolectric.buildActivity(CropActivity.class).setup().get();

    @Test
    public void savesTheAreaInImageCoordinates() {
        CropImageView view = activity.findViewById(R.id.crop_image_view);
        assertTrue("the view must be smaller than the image", view.getWidth() < 1080);
        view.setImageBitmap(Bitmap.createBitmap(1080, 1920, Bitmap.Config.ARGB_8888));
        view.setCropRect(view.getWholeImageRect());

        activity.findViewById(R.id.fab_save).performClick();
        ((androidx.appcompat.app.AlertDialog) ShadowDialog.getLatestDialog()).getButton(AlertDialog.BUTTON_POSITIVE).performClick();
        shadowOf(android.os.Looper.getMainLooper()).idle();

        Intent result = shadowOf(activity).getResultIntent();
        assertArrayEquals(new float[]{0, 0, 1080, 1920}, result.getFloatArrayExtra(Constant.CLIP_POINTS), 2);
    }

    @Test
    public void rotationDoesNotAskForTheImageAgain() {
        ActivityController<CropActivity> controller = Robolectric.buildActivity(CropActivity.class).setup();
        while (shadowOf(controller.get()).getNextStartedActivity() != null) ; // the first question is fine
        controller.recreate();
        assertNull(shadowOf(controller.get()).getNextStartedActivity());
    }

    @Test
    public void needsAnImage() {
        activity.findViewById(R.id.fab_save).performClick();
        assertNull(ShadowDialog.getLatestDialog());
    }
}
