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

package ai.loko.hk.ui;

import android.accessibilityservice.AccessibilityService;
import android.content.Intent;
import android.os.AsyncTask;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import ai.loko.hk.ui.answers.Engine;
import ai.loko.hk.ui.model.Question;
import ai.loko.hk.ui.services.Floating;
import ai.loko.hk.ui.utils.CustomToast;

import static android.os.Process.THREAD_PRIORITY_BACKGROUND;
import static android.os.Process.THREAD_PRIORITY_MORE_FAVORABLE;

/**
 * This accessibility may be discontinue in future;
 */
public class Accessibility extends AccessibilityService {

    private static final int OPTIONS = 3;

    /**
     * The view ids of a quiz app: the question, then its options. A single id means that all options share it.
     * The system only tells us about the apps in accessibilty.xml, so a new one has to be there too.
     */
    static final Map<String, String[]> VIEW_IDS = new HashMap<>();

    static {
        VIEW_IDS.put("com.showtimeapp", new String[]{"question", "answer"});
        VIEW_IDS.put("com.brainbaazi", new String[]{"text_question", "button_option1", "button_option2", "button_option3"});
        VIEW_IDS.put("qureka.live.game.show", new String[]{"question", "option_one", "option_two", "option_three"});
        VIEW_IDS.put("com.prodege.swagiq", new String[]{"txt_question", "lyt_answers"});
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        if (event.getEventType() != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return;
        AccessibilityNodeInfo source = event.getSource();
        String[] ids = VIEW_IDS.get(String.valueOf(event.getPackageName()));
        if (source == null || ids == null || Floating.question == null) return;

        String prefix = event.getPackageName() + ":id/";
        List<AccessibilityNodeInfo> questions = source.findAccessibilityNodeInfosByViewId(prefix + ids[0]);
        if (questions.isEmpty()) return;
        try {
            String question = questions.get(0).getText().toString();
            if (question.equals(Floating.question)) return; // the same screen sends several events
            String[] options = new String[OPTIONS];
            for (int i = 0; i < OPTIONS; i++) {
                boolean shared = ids.length == 2;
                options[i] = source.findAccessibilityNodeInfosByViewId(prefix + ids[shared ? 1 : i + 1])
                        .get(shared ? i : 0).getText().toString();
            }
            Floating.question = question;
            new Update(question).executeOnExecutor(AsyncTask.THREAD_POOL_EXECUTOR, new Question(question, Arrays.asList(options)));
        } catch (RuntimeException e) { // an option is missing or has no text
            new CustomToast(this, "Error:Accessibility is either switch off or disabled on this screen ").show();
        }
    }

    @Override
    public void onInterrupt() {
    }

    @Override
    protected void onServiceConnected() {
    }

    private class Update extends AsyncTask<Question, Void, Integer> {

        private final String question;
        private Engine engine;

        Update(String question) {
            this.question = question;
        }

        @Override
        protected Integer doInBackground(Question... questions) {
            android.os.Process.setThreadPriority(THREAD_PRIORITY_BACKGROUND + THREAD_PRIORITY_MORE_FAVORABLE);
            engine = new Engine(questions[0]);
            return engine.search();
        }

        @Override
        protected void onPostExecute(Integer answer) {
            if (!question.equals(Floating.question)) return; // the window is closed or has a newer question
            Intent i = new Intent(getApplicationContext(), Floating.class);
            i.putExtra(Floating.EXTRA_LABELS, engine.getLabels());
            i.putExtra(Floating.EXTRA_ANSWER, answer);
            i.setAction("search");
            startService(i);
        }
    }
}
