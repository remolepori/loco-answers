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

    @Test
    public void onlyTheLastQuestionMarkIsRemoved() {
        assertEquals("who said \"why?\" in 1950", parse(3, "Who said \"why?\" in 1950", "a", "b", "c").getText());
    }

    @Test
    public void emptyScreen() {
        assertNull(parse(3));
    }
}
