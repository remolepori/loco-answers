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

import android.app.Activity;
import android.content.Intent;
import android.os.AsyncTask;
import android.os.Looper;

import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.RecyclerView;

import org.junit.After;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.util.ReflectionHelpers;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.FutureTask;

import ai.loko.hk.ui.constants.Constant;
import ai.loko.hk.ui.db.AppDatabase;
import ai.loko.hk.ui.db.ProfileEntity;
import ai.loko.hk.ui.services.OCRFloating;
import ui.R;

import static java.util.Arrays.asList;
import static org.junit.Assert.assertEquals;
import static org.robolectric.Shadows.shadowOf;

@RunWith(RobolectricTestRunner.class)
public class ProfileActivityTest {

    private ProfileActivity activity = open();

    private static ProfileActivity open() {
        return Robolectric.buildActivity(ProfileActivity.class,
                new Intent().putExtra(OCRFloating.EXTRA_OPTION_COUNT, 4)).setup().get();
    }

    @After
    public void closeDatabase() throws Exception {
        saved();
        AppDatabase.getDatabase(activity).close();
        ReflectionHelpers.setStaticField(AppDatabase.class, "INSTANCE", null);
    }

    @Test
    public void replacesTheRunningOverlay() {
        activity.onActivityResult(Constant.CODE_FOR_SCREEN_CAPTURE, Activity.RESULT_OK, new Intent());

        assertEquals(OCRFloating.class.getName(), shadowOf(activity).getNextStoppedService().getComponent().getClassName());
        assertEquals(4, shadowOf(activity).getNextStartedService().getIntExtra(OCRFloating.EXTRA_OPTION_COUNT, 0));
    }

    @Test
    public void swipeDeletesExactlyThisProfile() throws Exception {
        add("first");
        add("second");
        add("third");
        assertEquals(asList("first", "second", "third"), saved());

        swipe(1);
        assertEquals(asList("first", "third"), saved());

        activity.findViewById(com.google.android.material.R.id.snackbar_action).performClick(); // undo
        assertEquals(asList("first", "second", "third"), saved());

        // Now with profiles that come from the database.
        activity = open();
        assertEquals(asList("first", "second", "third"), saved());
        swipe(2);
        assertEquals(asList("first", "second"), saved());
    }

    /** All profiles start at the same height. */
    private void add(String name) {
        activity.onActivityResult(ProfileActivity.CODE_FOR_CROP, Activity.RESULT_OK, new Intent()
                .putExtra(Constant.PROFILE_NAME, name)
                .putExtra(Constant.CLIP_POINTS, new float[]{0, 500, 1080, 1500}));
    }

    private void swipe(int position) {
        RecyclerView list = activity.findViewById(R.id.recycler_view);
        activity.onSwiped(list.findViewHolderForAdapterPosition(position), ItemTouchHelper.LEFT, position);
        shadowOf(Looper.getMainLooper()).idle();
    }

    /** Waits for all changes and returns the names in the database. */
    private List<String> saved() throws Exception {
        FutureTask<List<ProfileEntity>> query = new FutureTask<>(() -> AppDatabase.getDatabase(activity).profileDAO().getAll());
        AsyncTask.execute(query);
        List<String> names = new ArrayList<>();
        for (ProfileEntity profile : query.get()) names.add(profile.getName());
        shadowOf(Looper.getMainLooper()).idle();
        return names;
    }
}
