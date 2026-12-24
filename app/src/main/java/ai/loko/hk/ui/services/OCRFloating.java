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
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.os.AsyncTask;
import android.os.Build;
import android.os.IBinder;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;

import com.dd.processbutton.iml.ActionProcessButton;

import java.io.File;
import java.util.Collections;
import java.util.List;

import ai.loko.hk.ui.MainActivity;
import ai.loko.hk.ui.answers.Engine;
import ai.loko.hk.ui.data.Data;
import ai.loko.hk.ui.model.Question;
import ai.loko.hk.ui.ocr.ImageTextReader;
import ai.loko.hk.ui.ocr.Points;
import ai.loko.hk.ui.ocr.Screenshotter;
import ai.loko.hk.ui.ocr.TesseractImageTextReader;
import ai.loko.hk.ui.ocr.TextReader;
import ai.loko.hk.ui.utils.Utils;
import ui.R;

import static android.os.Process.THREAD_PRIORITY_BACKGROUND;
import static android.os.Process.THREAD_PRIORITY_MORE_FAVORABLE;


public class OCRFloating extends Service {

    public static final String EXTRA_OPTION_COUNT = "optionCount";
    /** Number of options the running overlay looks for, 0 if it is not running. */
    public static int runningOptionCount = 0;
    private static final int NOTIFICATION_ID = 1545;

    ActionProcessButton getAnswer;

    /** Where the question and its options are on the screen. */
    private Rect area;
    private NotificationManagerCompat notificationManager;
    private WindowManager mWindowManager;
    private View mFloatingView;
    private TextView[] options;
    private WindowManager.LayoutParams params;
    private Screenshotter screenshotter;
    private TextReader textReader;
    /** The settings that {@link #textReader} was made for. */
    private String textReaderSettings;
    private int optionCount = 3;

    @Override
    public void onCreate() {
        super.onCreate();
        android.os.Process.setThreadPriority(THREAD_PRIORITY_BACKGROUND + THREAD_PRIORITY_MORE_FAVORABLE);
        notificationManager = NotificationManagerCompat.from(this);

        mWindowManager = (WindowManager) getSystemService(WINDOW_SERVICE);
        mFloatingView = LayoutInflater.from(this).inflate(R.layout.floating, new LinearLayout(this));
        notification();
        int LAYOUT_FLAG;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            LAYOUT_FLAG = WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY;
        } else {
            LAYOUT_FLAG = WindowManager.LayoutParams.TYPE_PHONE;
        }

        params = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                LAYOUT_FLAG,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT);

        params.gravity = Gravity.TOP | Gravity.LEFT;
        params.x = 0;
        params.y = 100;

        if (mWindowManager != null) {
            mWindowManager.addView(mFloatingView, params);
        }

        mFloatingView.findViewById(R.id.head).setOnTouchListener(new View.OnTouchListener() {
            int initialX;
            private int initialY;
            private float initialTouchX;
            private float initialTouchY;

            @SuppressLint("ClickableViewAccessibility")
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
                        //Calculate the X and Y coordinates of the view.
                        params.x = initialX + (int) (event.getRawX() - initialTouchX);
                        params.y = initialY + (int) (event.getRawY() - initialTouchY);

                        //Update the layout with new X & Y coordinate
                        mWindowManager.updateViewLayout(mFloatingView, params);
                        return true;
                }
                return false;
            }
        });

        getAnswer = mFloatingView.findViewById(R.id.getanswer1);
        getAnswer.setMode(ActionProcessButton.Mode.PROGRESS);

        options = new TextView[]{
                mFloatingView.findViewById(R.id.optionA),
                mFloatingView.findViewById(R.id.optionB),
                mFloatingView.findViewById(R.id.optionC),
                mFloatingView.findViewById(R.id.optionD)};

        openTextReader();

        screenshotter = new Screenshotter(getApplicationContext(), bitmap -> {
            if (bitmap == null) {
                getAnswer.setProgress(0);
                Toast.makeText(this, R.string.screenshot_failed, Toast.LENGTH_SHORT).show();
                return;
            }
            getAnswer.setProgress(25);
            getAnswer.setEnabled(false);
            new ProcessImageAndSearch().executeOnExecutor(AsyncTask.THREAD_POOL_EXECUTOR, bitmap);
        });

        getAnswer.setOnClickListener(v -> {
            getAnswer.setProgress(10);
            openTextReader();
            screenshotter.takeScreenshot();
        });

        area = new Rect((int) Points.X1, (int) Points.Y1, (int) Points.X2, (int) Points.Y2);
    }

    /** Follows the settings, because the user can change them while the overlay runs. */
    private void openTextReader() {
        String settings = Data.IS_TESSERACT_OCR_USE ? Data.TESSERACT_DATA + Data.TESSERACT_LANGUAGE : "";
        if (settings.equals(textReaderSettings)) return;
        if (textReader != null) textReader.close(); // not in use, the button is off during a search
        textReader = Data.IS_TESSERACT_OCR_USE
                ? new TesseractImageTextReader(Data.TESSERACT_DATA, Data.TESSERACT_LANGUAGE)
                : new ImageTextReader(getApplicationContext());
        textReaderSettings = settings;
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && "stop".equalsIgnoreCase(intent.getAction())) {
            stopSelf();
        } else if (intent != null) {
            optionCount = intent.getIntExtra(EXTRA_OPTION_COUNT, 3);
            runningOptionCount = optionCount;
            mFloatingView.findViewById(R.id.rowD).setVisibility(optionCount == 4 ? View.VISIBLE : View.GONE);
        }
        // A restart by the system would have no permission for screenshots.
        return START_NOT_STICKY;
    }

    private void notification() {
        Intent i = new Intent(this, OCRFloating.class);
        i.setAction("stop");
        PendingIntent pi = PendingIntent.getService(this, 0, i, 0);
        PendingIntent pendingIntent = PendingIntent.getActivity(this, 0, new Intent(this, MainActivity.class), 0);
        NotificationCompat.Builder mBuilder = new NotificationCompat.Builder(getApplicationContext(), "stop");
        mBuilder.setContentText("Trivia Hack: Committed to speed and performance :)")
                .setContentTitle("Tap to remove overlay screen")
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setContentIntent(pi)
                .setSmallIcon(R.mipmap.ic_launcher_round)
                .setOngoing(true).setAutoCancel(true)
                .addAction(android.R.drawable.ic_menu_more, "Open Trivia Hack", pendingIntent);

        notificationManager.notify(NOTIFICATION_ID, mBuilder.build());

    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        if (mFloatingView != null) mWindowManager.removeView(mFloatingView);
        notificationManager.cancel(NOTIFICATION_ID); // not all, reports about errors must stay
        runningOptionCount = 0;
        screenshotter.close();
        AsyncTask.execute(textReader::close);
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    private class ProcessImageAndSearch extends AsyncTask<Bitmap, Integer, Integer> {
        private Bitmap image;
        private List<String> lines = Collections.emptyList();
        private String[] labels;
        private int errorMessage;

        @Override
        protected void onPostExecute(Integer answer) {
            Utils.showAnswer(options, labels, answer);
            if (answer == Engine.NO_ANSWER) {
                Toast.makeText(getApplicationContext(), errorMessage, Toast.LENGTH_SHORT).show();
            }
            getAnswer.setProgress(100);
            getAnswer.setEnabled(true);

            File logs = Data.IMAGE_LOGS_STORAGE ? getExternalFilesDir("logs") : null;
            if (logs != null) AsyncTask.execute(() -> Utils.writeLog(logs, image, lines));
        }

        @Override
        protected Integer doInBackground(Bitmap... bitmaps) {
            android.os.Process.setThreadPriority(THREAD_PRIORITY_BACKGROUND + THREAD_PRIORITY_MORE_FAVORABLE);
            labels = new String[optionCount];
            image = Utils.crop(bitmaps[0], area);
            if (Data.GRAYSCALE_IAMGE_FOR_OCR) {
                image = Utils.convertToGrayscale(image);
            }
            if (Data.ENLARGE_IMAGE_FOR_OCR) {
                image = Utils.enlarge(image);
            }
            publishProgress(40);

            if (!textReader.isReady()) {
                errorMessage = R.string.ocr_not_ready;
                textReaderSettings = null; // open it again for the next question, the data may be there then
                return Engine.NO_ANSWER;
            }
            lines = textReader.read(image);
            publishProgress(65);

            Question question = Question.fromLines(lines, optionCount);
            if (question == null) {
                errorMessage = R.string.options_not_recognized;
                return Engine.NO_ANSWER;
            }
            Engine engine = new Engine(question);
            int answer = engine.search();
            labels = engine.getLabels();
            errorMessage = R.string.no_answer_found;
            return answer;
        }

        @Override
        protected void onProgressUpdate(Integer... values) {
            getAnswer.setProgress(values[0]);
        }
    }
}
