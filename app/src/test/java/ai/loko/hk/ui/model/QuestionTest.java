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

import org.junit.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

public class QuestionTest {

    private static Question parse(int optionCount, String... lines) {
        return Question.fromLines(Arrays.asList(lines), optionCount);
    }

    @Test
    public void splitsQuestionAndOptions() {
        Question q = parse(3, "Who wrote ", "", "Hamlet? ", " Goethe ", "Shakespeare", " ", "J.K. Rowling");
        assertEquals("who wrote hamlet", q.getText());
        assertEquals(Arrays.asList("goethe", "shakespeare", "j.k. rowling"), q.getOptions());
    }

    @Test
    public void missingOptionIsNotReplacedByTheQuestion() {
        assertNull(parse(3, "Who wrote Hamlet?", "Goethe", "Shakespeare"));
        assertNull(parse(3, "Who wrote", "Hamlet?", "Goethe", "Shakespeare"));
        assertNull(parse(4, "Who wrote", "Hamlet?", "Goethe", "Shakespeare", "Rowling"));
    }

    /** The answers would move up by one, and the first one would become a part of the question. */
    @Test
    public void extraLineIsNotAnOption() {
        assertNull(parse(3, "Which film won 11 Oscars?", "The Lord of the Rings:", "The Return of the King", "Gladiator", "Avatar"));
        assertNull(parse(3, "What is the capital of France?", "Paris", "London", "Berlin", "12"));
        assertEquals("the capital of france is", parse(3, "The capital of France", "is", "Paris", "London", "Berlin").getText());
    }

    /** Where the reader sees a gap, there is an empty line. */
    @Test
    public void longOptionTakesTwoLines() {
        List<String> options = Arrays.asList("the lord of the rings: the return of the king", "gladiator", "avatar");
        Question q = parse(3, "Which film", "won 11 Oscars?", "", "The Lord of the Rings:", "The Return of the King", "", "Gladiator", "", "Avatar");
        assertEquals("which film won 11 oscars", q.getText());
        assertEquals(options, q.getOptions());
        assertEquals(options, parse(3, "Which film?", " ", "A) The Lord of the Rings:", "The Return of the King", " ", "B) Gladiator", " ", "C) Avatar").getOptions());
    }

    @Test
    public void numberReadTwiceIsOneNumber() {
        assertEquals(Arrays.asList("6", "5", "7"), parse(3, "How many players?", "6", "5 5", "C) 7 7").getOptions());
        assertEquals(Arrays.asList("20 200", "5 55", "duran duran"), parse(3, "Which one?", "20 200", "5 55", "Duran Duran").getOptions());
    }

    @Test
    public void squareKilometersAreNotAQuestion() {
        Question q = parse(3, "How large is Switzerland?", "35'410 km?", "41285 km\u00b2", "9 m?");
        assertEquals("how large is switzerland", q.getText());
        assertEquals(Arrays.asList("35'410 km\u00b2", "41285 km\u00b2", "9 m\u00b2"), q.getOptions());
        assertEquals(Arrays.asList("who am?", "you?"), parse(2, "Which song?", "Who am?", "You?").getOptions());
    }

    /** Lines from a real screen with rounded buttons. */
    @Test
    public void framesOfButtonsAreNotText() {
        Question q = parse(3, "Which planet is known as the red", "planet?", "( Venus ~", "( Mars", "\\", "( Pluto");
        assertEquals("which planet is known as the red planet", q.getText());
        assertEquals(Arrays.asList("venus", "mars", "pluto"), q.getOptions());
    }

    @Test
    public void marksOfAnOptionStay() {
        List<String> options = Arrays.asList("(500) days of summer", "who?", "#", "50 %");
        assertEquals(options, parse(4, "Which?", "(500) Days of Summer", "Who?", "#", "50 %").getOptions());
    }

    /** Lines like ML Kit reads them: the letter is a part of the line, a line of its own, twice there or missing. */
    @Test
    public void lettersInFrontOfTheOptionsAreRemoved() {
        for (String options : new String[]{
                "A Rhine|B Danube|C Seine|D Po", "A. Rhine|B. Danube|C. Seine|D. Po", "a) Rhine|b) Danube|c) Seine|d) Po",
                "(A) Rhine|(B) Danube|(C) Seine|(D) Po", "[A] Rhine|[B] Danube|[C] Seine|[D] Po",
                "A: Rhine|B: Danube|C: Seine|D: Po", "A - Rhine|B - Danube|C - Seine|D - Po",
                "Rhine|A|Danube|B|C|Seine|Po|D", "A) Rhine|A|(B) Danube|Seine|Po", "Rhine|Danube|Seine|D Po", "Rhine|Danube|A|Seine|Po"}) {
            Question q = parse(4, ("Which river flows|through Paris?|" + options).split("\\|"));
            assertEquals(options, "which river flows through paris", q.getText());
            assertEquals(options, Arrays.asList("rhine", "danube", "seine", "po"), q.getOptions());
        }
        // Two buttons in a row: the letters are not always in order. And no question mark.
        Question q = parse(4, "The capital of Canada is", "B Ottawa", "A Toronto", "D Calgary", "C Montreal");
        assertEquals("the capital of canada is", q.getText());
        assertEquals(Arrays.asList("ottawa", "toronto", "calgary", "montreal"), q.getOptions());
    }

    @Test
    public void wordsNamesAndAnswersOfOneLetterStay() {
        for (String options : new String[]{"a star is born|black panther|a hard day's night", "l. messi|c. ronaldo|k. mbapp\u00e9", "a|c|k"}) {
            Question q = parse(3, ("Which|of these|is it?|" + options).split("\\|"));
            assertEquals(Arrays.asList(options.split("\\|")), q.getOptions());
        }
    }

    @Test
    public void onlyTheLastQuestionMarkIsRemoved() {
        assertEquals("who said \"why?\" in 1950", parse(3, "Who said \"why?\" in 1950", "a", "b", "c").getText());
    }

    @Test
    public void hintAfterTheQuestionMarkBelongsToTheQuestion() {
        Question q = parse(3, "How many borders has Russia?", "(Not including", "disputed ones)", "12", "13", "14");
        assertEquals("how many borders has russia? (not including disputed ones)", q.getText());
    }

    @Test
    public void emptyScreen() {
        assertNull(parse(3));
    }
}
