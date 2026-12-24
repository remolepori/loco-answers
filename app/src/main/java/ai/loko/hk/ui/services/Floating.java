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
import android.widget.Toast;

import com.dd.processbutton.iml.ActionProcessButton;

import ai.loko.hk.ui.activities.ForegroundActivity;
import ai.loko.hk.ui.answers.Engine;
import ai.loko.hk.ui.utils.Utils;
import ui.R;

/** Shows the answers that {@link ai.loko.hk.ui.Accessibility} finds. */
public class Floating extends Overlay {

    public static final String EXTRA_LABELS = "labels";
    public static final String EXTRA_ANSWER = "answer";
    /** Question and options that the window shows an answer for. Null if it is closed, empty if it takes the next ones. */
    public static String question;

    public Floating() {
        super(1234, "Trivia Hack most accurate answer");
    }

    @Override
    public void onCreate() {
        super.onCreate();
        question = "";
        getAnswer.setMode(ActionProcessButton.Mode.ENDLESS);
        getAnswer.setOnClickListener(v -> {
            question = ""; // the user may ask the same question again
            startActivity(new Intent(this, ForegroundActivity.class).setFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            getAnswer.setProgress(1);
        });
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && "search".equals(intent.getAction())) {
            int answer = intent.getIntExtra(EXTRA_ANSWER, Engine.NO_ANSWER);
            Utils.showAnswer(options, intent.getStringArrayExtra(EXTRA_LABELS), answer);
            getAnswer.setProgress(0);
            if (answer == Engine.NO_ANSWER) {
                Toast.makeText(this, R.string.no_answer_found, Toast.LENGTH_SHORT).show();
            }
        }
        return super.onStartCommand(intent, flags, startId);
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        question = null;
    }
}
