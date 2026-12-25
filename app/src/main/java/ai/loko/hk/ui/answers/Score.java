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

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Counts how often each option occurs in a text and picks the best one. */
class Score {

    private static final Set<String> FILL_WORDS = new HashSet<>(Arrays.asList(
            "the", "of", "a", "an", "?", "&", "and", ",", "in", "-", ""));
    /** From 2 to 12, larger numbers are mostly written with digits. */
    private static final String[] NUMBER_WORDS = {"zwei|two", "drei|three", "vier|four", "f\u00fcnf|five", "sechs|six",
            "sieben|seven", "acht|eight", "neun|nine", "zehn|ten", "elf|eleven", "zw\u00f6lf|twelve"};
    private static final Pattern HOW_MANY = Pattern.compile("\\b(?:wie ?viele?|how many) (\\p{L}{3,})");

    final int[] values;
    /** One line per option for the user, e.g. "new(3) york(2) =(2)". */
    final String[] labels;
    /** An option like "A" is a word of every English text, so its hits say nothing. */
    private boolean uncountable;

    /** @param question in lower case, like the text and the options */
    Score(String text, String question, List<String> options) {
        // Without digits the words themselves are asked for: "What is French for four?"
        if (options.toString().matches(".*\\d.*")) {
            options = Arrays.asList(unifyNumbers(String.join("\n", options), true).split("\n", -1));
            // If all options are small, "42,195 km" is a decimal number and counts for "42".
            boolean thousands = options.toString().matches(".*\\d{4}.*");
            text = onlyNumbersOfNoun(unifyNumbers(text, thousands), question, options);
        }
        int n = options.size();
        values = new int[n];
        labels = new String[n];
        double[] wordHits = new double[n]; // the average word of an option

        for (int i = 0; i < n; i++) {
            int words = 0;
            StringBuilder label = new StringBuilder();
            for (String word : options.get(i).split("\\s+")) {
                label.append(word);
                if (!FILL_WORDS.contains(word)) {
                    int hits = count(word, text);
                    wordHits[i] += hits;
                    words++;
                    label.append('(').append(hits).append(')');
                }
                label.append(' ');
            }
            labels[i] = label.toString();
            values[i] = count(options.get(i), text);
            wordHits[i] /= Math.max(words, 1);
            uncountable |= words == 0;
        }

        boolean onlyWords = allEqual(values); // whole options do not tell them apart
        for (int i = 0; i < n; i++) {
            // The mean of both, so that an option of two words gets no more points than one of one word.
            values[i] = (int) Math.round(onlyWords ? wordHits[i] : Math.sqrt(values[i] * wordHits[i]));
            labels[i] += "=(" + values[i] + ")";
        }
    }

    /** The quiz writes "8" and "384'400", the pages also "acht", "384.400" and "384 400". */
    private static String unifyNumbers(String text, boolean thousands) {
        if (thousands) text = text.replaceAll("(?<=\\b\\d{1,3})['., ](?=\\d{3}\\b)", "");
        for (int i = 0; i < NUMBER_WORDS.length; i++) {
            text = text.replaceAll("\\b(" + NUMBER_WORDS[i] + ")\\b", Integer.toString(i + 2));
        }
        return text;
    }

    /**
     * "How many humps?": only "two humps" says something about it, not every "two". There "no" and "a" are numbers, too.
     *
     * @return the whole text if it has none of the options there
     */
    private static String onlyNumbersOfNoun(String text, String question, List<String> options) {
        Matcher howMany = HOW_MANY.matcher(question);
        if (!howMany.find()) return text;
        // "zwei H\u00f6rner" and "ein Horn", also "ein grosses Horn"
        String noun = " (\\S+ )?" + howMany.group(1).replaceAll("(?<=.{3})(ies|e[nrs]?|n|s)$", "")
                .replaceAll("[a\u00e4]", "[a\u00e4]").replaceAll("[o\u00f6]", "[o\u00f6]").replaceAll("[u\u00fc]", "[u\u00fc]");
        String result = text.replaceAll("\\b(kein(e[mnrs]?)?|no|null|zero)(?=" + noun + ")", "0")
                .replaceAll("\\b(ein(e[mnrs]?|s)?|an?|one)(?=" + noun + ")", "1")
                .replaceAll("\\b\\d++([.,]\\d++)?+(?!" + noun + ")", "");
        for (String option : options) {
            if (count(option, result) > 0) return result;
        }
        return text;
    }

    /**
     * @param negative true if the question asks for the option that does not fit
     * @return index of the option with the most (negative: fewest) hits, or
     * {@link Engine#NO_ANSWER} if there is more than one or an option cannot be counted
     */
    int best(boolean negative) {
        int best = 0;
        boolean tie = false;
        for (int i = 1; i < values.length; i++) {
            int lead = negative ? values[best] - values[i] : values[i] - values[best];
            if (lead > 0) {
                best = i;
                tie = false;
            } else if (lead == 0) {
                tie = true;
            }
        }
        return tie || uncountable ? Engine.NO_ANSWER : best;
    }

    /** @return true if the text tells the options apart */
    boolean isUseful() {
        return !allEqual(values);
    }

    private static boolean allEqual(int[] values) {
        for (int value : values) {
            if (value != values[0]) return false;
        }
        return true;
    }

    static int count(String phrase, String text) {
        if (phrase.isEmpty()) return 0;
        // Not \b: it needs a letter or digit next to it and never matches after "50%".
        Matcher m = Pattern.compile("(?<!\\w)" + Pattern.quote(phrase) + "(?!\\w)").matcher(text);
        int count = 0;
        while (m.find()) count++;
        return count;
    }
}
