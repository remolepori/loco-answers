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

import android.os.SystemClock;
import android.util.Log;

import org.jsoup.Connection;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;

import java.io.IOException;
import java.net.URLEncoder;
import java.util.regex.Pattern;

import ai.loko.hk.ui.data.Data;
import ai.loko.hk.ui.model.Question;
import ai.loko.hk.ui.utils.Logger;

/** Searches the web for a question and picks the option that fits best. */
public class Engine {

    public static final int NO_ANSWER = -1;

    private static final Pattern NEGATION = Pattern.compile(
            "\\s*(?<![\\w-])(not|never|none|cannot|\\w+n't|except|(?<!at )least|incorrect(ly)?"
                    + "|nicht|nie(mals)?|kein(e[mnrs]?|s)?)(?![\\w-])");
    /** "Never Say Never" or "... a person who does not eat meat": such a negation does not ask for the odd one out. */
    private static final Pattern TITLE_OR_DESCRIPTION = Pattern.compile(
            "\"[^\"]*\"|(?<!\\w)'.*?'(?!\\w)|(?<=\\w )(that|who)\\b.*");
    /**
     * "which is not ...", but not "... (not including ...)".
     * Checked with 6822 questions of opentdb.com and the-trivia-api.com, and 5538 German ones of quizworld.de.
     */
    private static final Pattern ABOUT_THE_OPTIONS = Pattern.compile(
            "\\b((of|among) (these|those|them)|the following)\\b"
                    + "|\\b(is|are|was|were|do|does|did)\\b[^,(]* not\\b"
                    + "|\\b(is|are|was|were|does|did|has|have|had)n't\\b"
                    + "|(\\b(was|were|has|have|had)|'s) (not|never)\\b"
                    + "|\\b(welche[mnrs]?|was|we[mnr]|wo|wann)\\b[^,:?]*"
                    + " (nicht(?! nur| fehlen| wegzudenken)|nie(mals)?|kein(e[mnrs]?|s)?)(?![\\w-])");
    /** "Welches Land hat keine Armee?": the web names exactly the exception that the question asks for. */
    private static final Pattern KNOWN_EXCEPTION = Pattern.compile(
            "(\\b(hat|haben|hatten?)\\b[^.]* kein|\\b(kann|k\u00f6nnen|konnten?)\\b[^.]* nicht"
                    + "|\\b(einzig\\w*|mehr|sondern)\\b)[^.]*$");

    private final Question question;
    private String[] labels;

    public Engine(Question question) {
        this.question = question;
        labels = question.getOptions().toArray(new String[0]);
    }

    /** @return index of the answer, or {@link #NO_ANSWER} */
    public int search() {
        boolean negative = isNegative(question.getText());
        String query = negative ? NEGATION.matcher(question.getText()).replaceAll("").trim() : question.getText();
        query = query.replace("\"", ""); // a search for exactly these words finds nothing if one letter was misread

        for (String searchUrl : new String[]{Data.BASE_SEARCH_URL, Data.FALLBACK_SEARCH_ENGINE}) {
            try {
                String page = Question.normalize(fetch(searchUrl, query));
                Score score = new Score(page, question.getText(), question.getOptions());
                labels = score.labels;
                // Not after a tie: the numbers help the user more than the weaker second engine.
                if (score.isUseful()) return score.best(negative);
            } catch (IOException e) {
                Log.w("Engine", e.toString()); // normal, reports about it would hide the real errors
            } catch (Exception e) {
                Logger.logException(e);
            }
        }
        return NO_ANSWER;
    }

    /** @return true if the option with the fewest hits fits best */
    static boolean isNegative(String question) {
        String asked = TITLE_OR_DESCRIPTION.matcher(question).replaceAll(" ");
        return ABOUT_THE_OPTIONS.matcher(asked).find() && NEGATION.matcher(asked).find()
                && !KNOWN_EXCEPTION.matcher(asked).find();
    }

    /** @return one line per option with its hits */
    public String[] getLabels() {
        return labels;
    }

    /** Overridden in tests. */
    String fetch(String searchUrl, String query) throws IOException {
        // A quiz question is open for about 10 seconds. Jsoup waits only half of its timeout for the first byte.
        Connection search = Jsoup.connect(searchUrl + URLEncoder.encode(query, "UTF-8") + "&num=20")
                .userAgent(Data.USER_AGENT).timeout(5_000);
        Connection.Response response = search.execute();
        // DuckDuckGo answers with 202 when it asks for a proof that we are not a robot. The next search works again.
        if (response.statusCode() == 202) {
            SystemClock.sleep(1_000);
            response = search.execute();
        }
        if (response.statusCode() != 200) throw new IOException(response.statusCode() + " from " + searchUrl);
        Document page = response.parse();
        page.select("select").remove(); // a menu with all countries would count as hits
        return page.body().text();
    }
}
