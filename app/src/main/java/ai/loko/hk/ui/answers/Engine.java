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

package ai.loko.hk.ui.answers;

import org.jsoup.Connection;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;

import java.io.IOException;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import ai.loko.hk.ui.data.Data;
import ai.loko.hk.ui.model.Question;
import ai.loko.hk.ui.utils.Logger;

/** Searches the web for a question and picks the option that fits best. */
public class Engine {

    public static final int NO_ANSWER = -1;

    private static final List<String> NEGATIVE_WORDS = Arrays.asList(
            "not", "least", "never", "incorrect", "incorrectly", "none", "cannot", "can't", "didn't");

    private final Question question;
    private String[] labels;

    public Engine(Question question) {
        this.question = question;
        labels = question.getOptions().toArray(new String[0]);
    }

    /** @return index of the answer, or {@link #NO_ANSWER} */
    public int search() {
        List<String> words = new ArrayList<>(Arrays.asList(question.getText().split("\\s+")));
        boolean negative = words.removeAll(NEGATIVE_WORDS);
        StringBuilder query = new StringBuilder();
        for (String word : words) query.append(word).append(' ');

        for (String searchUrl : new String[]{Data.BASE_SEARCH_URL, Data.FALLBACK_SEARCH_ENGINE}) {
            try {
                String page = Question.normalize(fetch(searchUrl, query.toString().trim()));
                Score score = new Score(page, question.getOptions());
                labels = score.labels;
                // Not after a tie: the numbers help the user more than the weaker second engine.
                if (score.isUseful()) return score.best(negative);
            } catch (Exception e) {
                Logger.logException(e);
            }
        }
        return NO_ANSWER;
    }

    /** @return one line per option with its hits */
    public String[] getLabels() {
        return labels;
    }

    /** Overridden in tests. */
    String fetch(String searchUrl, String query) throws IOException {
        // A quiz question is open for about 10 seconds. Jsoup waits only half of its timeout for the first byte.
        Connection.Response response = Jsoup.connect(searchUrl + URLEncoder.encode(query, "UTF-8") + "&num=20")
                .userAgent(Data.USER_AGENT).timeout(5_000).execute();
        // DuckDuckGo answers with 202 when it asks for a proof that we are not a robot.
        if (response.statusCode() != 200) throw new IOException(response.statusCode() + " from " + searchUrl);
        Document page = response.parse();
        page.select("select").remove(); // a menu with all countries would count as hits
        return page.body().text();
    }
}
