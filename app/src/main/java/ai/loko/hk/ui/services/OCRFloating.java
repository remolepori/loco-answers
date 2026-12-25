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

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Rect;
import android.os.AsyncTask;
import android.view.View;
import android.widget.Toast;

import com.dd.processbutton.iml.ActionProcessButton;

import java.io.File;
import java.util.Collections;
import java.util.List;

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

/** Takes a screenshot, reads the question in it and shows the answer. */
public class OCRFloating extends Overlay {

    public static final String EXTRA_OPTION_COUNT = "optionCount";
    /** Number of options the running overlay looks for, 0 if it is not running. */
    public static int runningOptionCount = 0;

    /** Where the question and its options are on the screen. */
    private Rect area;
    private Screenshotter screenshotter;
    private TextReader textReader;
    /** The settings that {@link #textReader} was made for. */
    private String textReaderSettings;
    private int optionCount = 3;

    public OCRFloating() {
        super(1545, "Trivia Hack: Committed to speed and performance :)");
    }

    @Override
    public void onCreate() {
        super.onCreate();
        getAnswer.setMode(ActionProcessButton.Mode.PROGRESS);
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
                : new ImageTextReader();
        textReaderSettings = settings;
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        super.onStartCommand(intent, flags, startId);
        if (intent != null && intent.hasExtra(EXTRA_OPTION_COUNT)) {
            optionCount = intent.getIntExtra(EXTRA_OPTION_COUNT, 3);
            runningOptionCount = optionCount;
            window.findViewById(R.id.rowD).setVisibility(optionCount == 4 ? View.VISIBLE : View.GONE);
            moveBelow(area.bottom); // above it covers the question, and is read together with it
        }
        // A restart by the system would have no permission for screenshots.
        return START_NOT_STICKY;
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        runningOptionCount = 0;
        screenshotter.close();
        AsyncTask.execute(textReader::close);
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
            Question question = read(image);
            if (question == null) {
                // On a small screen the reader misses options like "6", in color it reads "6 6".
                Bitmap larger = Utils.enlarge(Utils.convertToGrayscale(image));
                question = read(larger);
                if (question == null) { // for the reader a round "0" is only a circle, but not if it is higher
                    question = read(Bitmap.createScaledBitmap(larger, larger.getWidth(), larger.getHeight() * 3 / 2, true));
                }
            }
            publishProgress(65);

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

        private Question read(Bitmap image) {
            lines = textReader.read(image);
            return Question.fromLines(lines, optionCount);
        }

        @Override
        protected void onProgressUpdate(Integer... values) {
            getAnswer.setProgress(values[0]);
        }
    }
}
