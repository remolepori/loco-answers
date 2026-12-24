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

import android.content.Context;
import android.content.Intent;
import android.view.View;
import android.view.WindowManager;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.android.controller.ServiceController;
import org.robolectric.shadow.api.Shadow;
import org.robolectric.shadows.ShadowWindowManagerImpl;

import ui.R;

import static org.junit.Assert.assertEquals;

@RunWith(RobolectricTestRunner.class)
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

            service.destroy();
            assertEquals(0, OCRFloating.runningOptionCount);
        }
    }
}
