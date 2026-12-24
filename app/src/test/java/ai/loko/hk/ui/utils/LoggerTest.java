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

import androidx.recyclerview.widget.RecyclerView;

import com.balsikandar.crashreporter.R;
import com.balsikandar.crashreporter.ui.CrashReporterActivity;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;

import java.io.IOException;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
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

        CrashReporterActivity activity = Robolectric.buildActivity(CrashReporterActivity.class,
                shadowOf(notification.contentIntent).getSavedIntent()).setup().get();
        assertEquals(1, ((RecyclerView) activity.findViewById(R.id.exceptionRecyclerView)).getAdapter().getItemCount());
        assertEquals(0, ((RecyclerView) activity.findViewById(R.id.crashRecyclerView)).getAdapter().getItemCount());
    }
}
