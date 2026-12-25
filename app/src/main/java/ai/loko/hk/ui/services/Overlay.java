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

import android.annotation.SuppressLint;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.os.Build;
import android.os.IBinder;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;

import com.dd.processbutton.iml.ActionProcessButton;

import ai.loko.hk.ui.MainActivity;
import ui.R;

import static android.os.Process.THREAD_PRIORITY_BACKGROUND;
import static android.os.Process.THREAD_PRIORITY_MORE_FAVORABLE;

/** A window in front of the quiz app: the options and a button that asks for the answer. */
abstract class Overlay extends Service {

    private static final String ACTION_STOP = "stop";

    ActionProcessButton getAnswer;
    TextView[] options;
    View window;

    private final int notificationId;
    private final String notificationText;
    private WindowManager windowManager;
    private WindowManager.LayoutParams params;

    Overlay(int notificationId, String notificationText) {
        this.notificationId = notificationId;
        this.notificationText = notificationText;
    }

    @Override
    public void onCreate() {
        super.onCreate();
        android.os.Process.setThreadPriority(THREAD_PRIORITY_BACKGROUND + THREAD_PRIORITY_MORE_FAVORABLE);

        window = LayoutInflater.from(this).inflate(R.layout.floating, new LinearLayout(this));
        getAnswer = window.findViewById(R.id.getanswer1);
        options = new TextView[]{
                window.findViewById(R.id.optionA),
                window.findViewById(R.id.optionB),
                window.findViewById(R.id.optionC),
                window.findViewById(R.id.optionD)};

        params = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                        ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                        : WindowManager.LayoutParams.TYPE_PHONE,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT);
        params.gravity = Gravity.TOP | Gravity.LEFT;
        params.y = 100;
        windowManager = (WindowManager) getSystemService(WINDOW_SERVICE);
        windowManager.addView(window, params);
        moveWithTheFinger();
        showNotification();
    }

    /** Moves the window directly below this line of the screen, if there is enough room. */
    void moveBelow(int y) {
        window.post(() -> { // only a window on the screen knows where the navigation bar begins
            Rect room = new Rect();
            window.getWindowVisibleDisplayFrame(room);
            if (!window.isAttachedToWindow() || y + window.getHeight() > room.bottom) return;
            // Counts from the edge of the screen like a screenshot, not from the status bar.
            params.flags |= WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN;
            params.y = y;
            windowManager.updateViewLayout(window, params);
        });
    }

    @SuppressLint("ClickableViewAccessibility")
    private void moveWithTheFinger() {
        window.findViewById(R.id.head).setOnTouchListener(new View.OnTouchListener() {
            private int initialX, initialY;
            private float initialTouchX, initialTouchY;

            @Override
            public boolean onTouch(View v, MotionEvent event) {
                switch (event.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        initialX = params.x;
                        initialY = params.y;
                        initialTouchX = event.getRawX();
                        initialTouchY = event.getRawY();
                        return true;
                    case MotionEvent.ACTION_MOVE:
                        params.x = initialX + (int) (event.getRawX() - initialTouchX);
                        params.y = initialY + (int) (event.getRawY() - initialTouchY);
                        windowManager.updateViewLayout(window, params);
                        return true;
                }
                return false;
            }
        });
    }

    private void showNotification() {
        PendingIntent stop = PendingIntent.getService(this, 0, new Intent(this, getClass()).setAction(ACTION_STOP), 0);
        PendingIntent open = PendingIntent.getActivity(this, 0, new Intent(this, MainActivity.class), 0);
        NotificationManagerCompat.from(this).notify(notificationId, new NotificationCompat.Builder(this, "stop")
                .setContentText(notificationText)
                .setContentTitle("Tap to remove overlay screen")
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setContentIntent(stop)
                .setSmallIcon(R.mipmap.ic_launcher_round)
                .setOngoing(true).setAutoCancel(true)
                .addAction(android.R.drawable.ic_menu_more, "Open Trivia Hack", open)
                .build());
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && ACTION_STOP.equals(intent.getAction())) stopSelf();
        return super.onStartCommand(intent, flags, startId);
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        windowManager.removeView(window);
        NotificationManagerCompat.from(this).cancel(notificationId); // not all, reports about errors must stay
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
