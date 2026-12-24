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

package ai.loko.hk.ui.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/** A question and its possible answers, in lower case so they can be compared with web text. */
public class Question {

    private final String text;
    private final List<String> options;

    public Question(String text, List<String> options) {
        String lower = text.trim().toLowerCase(Locale.ROOT);
        this.text = lower.endsWith("?") ? lower.substring(0, lower.length() - 1).trim() : lower;
        List<String> lowerOptions = new ArrayList<>();
        for (String option : options) lowerOptions.add(option.trim().toLowerCase(Locale.ROOT));
        this.options = Collections.unmodifiableList(lowerOptions);
    }

    /**
     * The last optionCount lines are the options, everything above is the question.
     *
     * @return null if the lines do not contain a question and all options
     */
    public static Question fromLines(List<String> lines, int optionCount) {
        List<String> filled = new ArrayList<>();
        for (String line : lines) {
            if (!line.trim().isEmpty()) filled.add(line.trim());
        }
        int questionLines = filled.size() - optionCount;
        if (questionLines < 1) return null;

        StringBuilder text = new StringBuilder();
        for (String line : filled.subList(0, questionLines)) text.append(line).append(' ');
        List<String> options = filled.subList(questionLines, filled.size());

        // The question reaches into the options: at least one option was not recognized.
        if (text.indexOf("?") == -1) {
            for (String option : options) {
                if (option.endsWith("?")) return null;
            }
        }
        return new Question(text.toString(), options);
    }

    public String getText() {
        return text;
    }

    public List<String> getOptions() {
        return options;
    }
}
