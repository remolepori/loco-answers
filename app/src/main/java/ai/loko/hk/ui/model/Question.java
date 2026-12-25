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
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** A question and its possible answers, normalized so they can be compared with web text. */
public class Question {

    /** The text recognition reads the frame of a button as marks like these. */
    private static final String FRAME = "[\\p{P}|~&&[^?%&@#*]]+";
    /** The letter of an option: "A Toronto", "B) Seine", "c - Oslo", or only "(D)" if the reader makes two lines of it. */
    private static final Pattern LETTER = Pattern.compile(
            "^[(\\[]?[a-d]\\s*[)\\].:|\\p{Pd}]*(\\s+|$)", Pattern.CASE_INSENSITIVE);

    private final String text;
    private final List<String> options;

    public Question(String text, List<String> options) {
        String normal = normalize(text);
        this.text = normal.endsWith("?") ? normal.substring(0, normal.length() - 1).trim() : normal;
        List<String> normalOptions = new ArrayList<>();
        for (String option : options) {
            // The text recognition reads a small "5" sometimes as "5 5", and "km\u00b2" often as "km?".
            normalOptions.add(normalize(option).replaceAll("^(\\d+) \\1$", "$1").replaceAll("\\b(k?m)\\?$", "$1\u00b2"));
        }
        this.options = Collections.unmodifiableList(normalOptions);
    }

    /**
     * Lower case, single spaces, straight quotes, "ss": one page writes "Schindler's" and "Strauss", the next one
     * a curly apostrophe and "Strau\u00df". The text recognition often reads the quote "\u00ab" as "<".
     */
    public static String normalize(String text) {
        return text.trim().toLowerCase(Locale.ROOT).replaceAll("\\s+", " ").replace("\u00df", "ss")
                .replaceAll("[\u2018-\u201b\u2039\u203a]", "'").replaceAll("[\u201c-\u201f\u00ab\u00bb<>]", "\"");
    }

    /**
     * @param lines from top to bottom, an empty line is a gap between two texts
     * @return null if the lines do not contain a question and all options
     */
    public static Question fromLines(List<String> lines, int optionCount) {
        Question question = fromTexts(lines, optionCount);
        if (question != null) return question;
        // A long option takes two lines, so everything between two gaps belongs together.
        return fromTexts(Arrays.asList(String.join("\n", lines).split("\n\\s*\n")), optionCount);
    }

    private static Question fromTexts(List<String> lines, int optionCount) {
        List<String> filled = new ArrayList<>();
        List<String> withoutLetters = new ArrayList<>();
        String letters = "";
        for (String line : lines) {
            // Only marks that stand alone, because "Who?" and "(500) Days of Summer" need theirs.
            String text = line.trim().replace('\n', ' ').replaceAll("^(" + FRAME + "\\s+)+|(\\s+" + FRAME + ")+$", "");
            if (text.isEmpty() || text.matches(FRAME)) continue;
            filled.add(text);
            Matcher letter = LETTER.matcher(text);
            String found = letter.find() ? letter.group().trim().toLowerCase(Locale.ROOT) : "";
            if (!letters.contains(found)) letters += found;
            text = letter.replaceFirst("");
            if (!text.isEmpty()) withoutLetters.add(text);
        }
        // A single "A" can be a word, and a single "C." a first name: "A Star Is Born", "C. S. Lewis".
        boolean labelled = !letters.matches("a?|.\\.");
        Question question = split(labelled ? withoutLetters : filled, optionCount);
        // In "Which vitamin?" the letters are the options.
        return question != null ? question : split(labelled ? filled : withoutLetters, optionCount);
    }

    /** The last optionCount lines are the options, everything above is the question. */
    private static Question split(List<String> filled, int optionCount) {
        int questionLines = filled.size() - optionCount;
        if (questionLines < 1) return null;

        StringBuilder text = new StringBuilder();
        for (String line : filled.subList(0, questionLines)) text.append(line).append(' ');
        List<String> options = filled.subList(questionLines, filled.size());

        // The question ends somewhere else, so an option is missing or takes two lines.
        // Only a hint like "(in 2018)" may follow the question mark.
        if (!text.toString().matches(".*\\?( \\(.*\\))? ")) {
            for (String line : filled) {
                if (line.endsWith("?")) return null;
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
