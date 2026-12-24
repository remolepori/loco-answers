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

import android.app.Notification;
import android.app.NotificationManager;
import android.content.Context;
import android.content.Intent;

import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.RecyclerView;

import com.balsikandar.crashreporter.R;
import com.balsikandar.crashreporter.ui.CrashReporterActivity;
import com.balsikandar.crashreporter.ui.LogMessageActivity;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.android.controller.ActivityController;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.robolectric.Shadows.shadowOf;

@RunWith(RobolectricTestRunner.class)
public class LoggerTest {

    @Test
    public void notificationOpensTheReport() throws Exception {
        NotificationManager manager = (NotificationManager) RuntimeEnvironment.getApplication()
                .getSystemService(Context.NOTIFICATION_SERVICE);
        Logger.logException(new IOException("connection lost"));
        for (int i = 0; i < 100 && shadowOf(manager).size() == 0; i++) Thread.sleep(50);

        Notification notification = shadowOf(manager).getAllNotifications().get(0);
        assertNotNull(manager.getNotificationChannel(notification.getChannelId()));

        ActivityController<CrashReporterActivity> activity = Robolectric.buildActivity(CrashReporterActivity.class,
                shadowOf(notification.contentIntent).getSavedIntent()).setup();
        assertReportIsInFront(activity);
        activity.recreate(); // the user turns the phone
        assertReportIsInFront(activity);
    }

    /** The list that the user sees has the report, the other one is empty. */
    private static void assertReportIsInFront(ActivityController<CrashReporterActivity> activity) {
        List<Fragment> lists = activity.get().getSupportFragmentManager().getFragments();
        assertEquals(2, lists.size());
        for (Fragment list : lists) {
            assertEquals(list.getUserVisibleHint() ? 1 : 0, ((RecyclerView) list.getView()).getAdapter().getItemCount());
        }
    }

    @Test
    public void userPicksWhoGetsTheReport() throws Exception {
        File log = File.createTempFile("report", ".txt");
        Files.write(log.toPath(), "connection lost".getBytes());
        LogMessageActivity activity = Robolectric.buildActivity(LogMessageActivity.class,
                new Intent().putExtra("LogMessage", log.getPath())).setup().get();
        shadowOf(activity).clickMenuItem(R.id.share_crash_log);

        Intent chooser = shadowOf(activity).getNextStartedActivity();
        assertEquals(Intent.ACTION_CHOOSER, chooser.getAction());
        Intent report = chooser.getParcelableExtra(Intent.EXTRA_INTENT);
        assertEquals(Intent.ACTION_SEND, report.getAction());
        String text = report.getStringExtra(Intent.EXTRA_TEXT);
        assertTrue(text, text.contains("connection lost") && text.contains("VERSION.RELEASE"));
    }
}
