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

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.Implementation;
import org.robolectric.annotation.Implements;
import org.robolectric.shadows.ShadowLog;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.Arrays;
import java.util.Collections;

import ai.loko.hk.ui.data.Data;
import ai.loko.hk.ui.model.Question;
import ai.loko.hk.ui.utils.Logger;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

@RunWith(RobolectricTestRunner.class)
public class EngineTest {

    /** A null page means that the search engine cannot be reached. */
    private static Engine engine(final String page, final String fallbackPage, String question, String... options) {
        return new Engine(new Question(question, Arrays.asList(options))) {
            @Override
            String fetch(String searchUrl, String query) throws IOException {
                String result = searchUrl.equals(Data.FALLBACK_SEARCH_ENGINE) ? fallbackPage : page;
                if (result == null) throw new IOException("blocked");
                return result;
            }
        };
    }

    @Test
    public void mostHitsWin() {
        assertEquals(1, engine("lion tiger tiger", "", "which cat?", "Lion", "Tiger", "Bear").search());
    }

    @Test
    public void negativeQuestionPicksFewestHits() {
        assertEquals(2, engine("lion lion tiger", "", "which is not a cat?", "Lion", "Tiger", "Bear").search());
    }

    @Test
    public void negativeQuestionStaysNegativeInFallback() {
        assertEquals(2, engine(null, "lion lion tiger", "which is not a cat?", "Lion", "Tiger", "Bear").search());
        assertEquals(2, engine("no hits", "lion lion tiger", "which is not a cat?", "Lion", "Tiger", "Bear").search());
    }

    /** Real quiz questions. */
    @Test
    public void negativeQuestionsAreRecognized() {
        for (String question : new String[]{
                "Which of these is NOT a capital city?",
                "Which of these characters wasn't a villain?",
                "All of the following are classified as Finno-Ugric languages EXCEPT:",
                "Which of the following spacecraft never touched the moon?",
                "The following Spanish provinces are in the north, except:",
                "Who was not in the band \"The Smiths\"?",
                "Which band name isn't a Stand?",
                "Which car brand does NOT belong to General Motors?",
                "Which character does voice actress Tara Strong NOT voice?",
                "On the cover of 'Abbey Road,' which of the Beatles is not wearing shoes?",
                "Which actor has not played Batman?",
                "Which country was never part of Yugoslavia?",
                "Who among these cannot vote?",
                "Who's NOT a member of The Beatles?",
        }) assertTrue(question, Engine.isNegative(new Question(question, Collections.emptyList()).getText()));
        for (String question : new String[]{
                "Which of these plays has the line \"To be, or not to be\"?",
                "Which of these bands sang \"Californication\", \"Can't Stop\" and \"Otherside\"?",
                "Which of these Latin phrases means 'A beard doesn't make one a philosopher'?",
                "Which singer released the song 'Don't Stop 'Til You Get Enough'?",
                "Which planet is never observable when the sky is fully dark?",
                "Who had a hit in 1988 with Don't Worry Be Happy?",
                "What is the only borough of New York City that is not on an island?",
                "What do you call a person who doesn't eat meat?",
                "Which of these countries has at least three official languages?",
                "How many countries share a border with Russia? (Not including disputed territories)",
                "How many rooms are there, not including the hallways?",
                "In what year did Halley's Comet, which will not appear again until 2061, approach Earth?",
                "Which of these is another name for the forget-me-not?",
        }) assertFalse(question, Engine.isNegative(new Question(question, Collections.emptyList()).getText()));
    }

    @Test
    public void germanNegativeQuestionsAreRecognized() {
        for (String question : new String[]{
                "Welches Land grenzt nicht an die Schweiz?",
                "Welches Tier ist KEIN S\u00e4ugetier?",
                "Welcher dieser Schauspieler spielte nie James Bond?",
                "In welcher dieser St\u00e4dte gibt es kein Disneyland?",
                "Mit wem war Elizabeth Taylor NICHT verheiratet?",
                "Die Beatles waren zu viert. Wer geh\u00f6rte nicht dazu?",
                "In welcher Kategorie erhielt \u00abTitanic\u00bb (1997) keinen Oscar?",
                "Die Eltern haben drei Kinder. Welches ist KEINES davon?",
                "Der Bund hat mehr als 20 Kantone. Welche Stadt ist nicht dabei?",
        }) assertTrue(question, Engine.isNegative(new Question(question, Collections.emptyList()).getText()));
        for (String question : new String[]{
                "Wer war der Mann, der nie lachte?",
                "Wer sagte: Das Leben ist nicht fair?",
                "Wer spielte Batman im Kino (nicht im Fernsehen)?",
                "Wer sang \u00abIch will nicht nach Berlin\u00bb?",
                "Wer spielte in \u201eSag niemals nie\u201c mit?",
                "Wer spielte in <Sag niemals nie\u00bb mit?", // as the text recognition reads it
                "Welches Land hat keine Armee?",
                "Welcher Vogel kann nicht fliegen?",
                "Der Fernseher l\u00e4uft nicht. Was ist kaputt?",
                "Was ist erlaubt? Du darfst nicht l\u00fcgen.",
                "Welcher Himmelsk\u00f6rper ist seit 2006 kein Planet mehr?",
                "Welcher Planet ist als einziger nicht nach einem Gott benannt?",
                "Wer war kein Maler, sondern Bildhauer?",
                "Wer malte nicht nur die Mona Lisa?",
                "Welche Zutat darf im Fondue nicht fehlen?",
                "Was ist aus dem Alltag nicht wegzudenken?",
                "Wie viele Kantone haben keinen See?",
                "Warum schwimmt Eisen nicht?",
        }) assertFalse(question, Engine.isNegative(new Question(question, Collections.emptyList()).getText()));
    }

    @Test
    public void negationIsOnlyRemovedFromNegativeQuestions() {
        assertEquals("which of these is a planet", askedFor("Which of these is NOT  a planet?"));
        assertEquals("which us president never married", askedFor("Which US president never married?"));
        assertEquals("welches tier ist s\u00e4ugetier", askedFor("Welches Tier ist KEIN S\u00e4ugetier?"));
        assertEquals("wie heisst ein vogel, der nicht fliegen kann", askedFor("Wie heisst ein Vogel, der nicht fliegen kann?"));
    }

    /** With them a search engine finds only exactly these words, and nothing if one letter was misread. */
    @Test
    public void searchesWithoutQuotes() {
        assertEquals("wer sang i believe i can fly", askedFor("Wer sang \u00abI Believe I Can Fly\u00bb?"));
        assertEquals("who sang it's my life", askedFor("Who sang \"It's My Life\"?"));
    }

    private static String askedFor(String question) {
        String[] asked = new String[1];
        new Engine(new Question(question, Arrays.asList("aa", "bb", "cc"))) {
            @Override
            String fetch(String searchUrl, String query) {
                asked[0] = query;
                return "";
            }
        }.search();
        return asked[0];
    }

    @Test
    public void tieIsNoAnswer() {
        assertEquals(Engine.NO_ANSWER, engine("aa dd dd dd dd", "", "which is not x", "aa", "bb", "cc", "dd").search());
        assertEquals(2, engine("aa bb cc cc", "", "q", "aa", "bb", "cc").search());

        // The user picks one of the two, so the second engine must not replace the numbers.
        Engine engine = engine("peru peru ireland ireland", "ireland", "potatoes?", "Spain", "Peru", "Ireland");
        assertEquals(Engine.NO_ANSWER, engine.search());
        assertArrayEquals(new String[]{"spain(0) =(0)", "peru(2) =(2)", "ireland(2) =(2)"}, engine.getLabels());
    }

    @Test
    public void noAnswerWithoutHits() {
        assertEquals(Engine.NO_ANSWER, engine("nothing", "nothing", "q", "lion", "tiger", "bear").search());
    }

    @Test
    public void noAnswerButOptionsWhenOffline() {
        Engine engine = engine(null, null, "q", "lion", "tiger", "bear");
        assertEquals(Engine.NO_ANSWER, engine.search());
        assertArrayEquals(new String[]{"lion", "tiger", "bear"}, engine.getLabels());
    }

    @Test
    @Config(shadows = FakeLogger.class)
    public void refusedSearchIsOnlyLogged() {
        FakeLogger.reports = 0;
        engine(null, null, "q", "lion", "tiger", "bear").search();
        assertEquals(2, ShadowLog.getLogsForTag("Engine").size());
        assertEquals(0, FakeLogger.reports);
    }

    /** Counts the error reports. */
    @Implements(Logger.class)
    public static class FakeLogger {
        static int reports;

        @Implementation
        protected static void logException(Exception e) {
            reports++;
        }
    }

    @Test
    public void positionDoesNotChangeTheScore() {
        String page = "new york new york new york city oslo oslo";
        assertEquals(3, engine(page, "", "q", "paris", "rome", "oslo", "new york").search());
        assertEquals(0, engine(page, "", "q", "new york", "rome", "oslo", "paris").search());
    }

    @Test
    public void optionOfTwoWordsGetsNoBonus() {
        String page = "united states united states united arab emirates states " + repeat("canada ", 4);
        Engine engine = engine(page, "", "longest coastline?", "Canada", "United States", "Mexico");
        assertEquals(0, engine.search());
        assertArrayEquals(new String[]{"canada(4) =(4)", "united(3) states(3) =(2)", "mexico(0) =(0)"}, engine.getLabels());
    }

    /** Nobody writes the first name every time. But one of four words is only chance. */
    @Test
    public void wordsCountIfNoOptionIsThereAsAWhole() {
        assertEquals(1, engine("says rowling", "", "who wrote it?", "Dan Brown", "J.K. Rowling", "Stephen King").search());
        assertEquals(Engine.NO_ANSWER, engine("my dog", "", "which song?", "Where Is My Mind", "Rusty Cage", "Muse").search());
        assertEquals(Engine.NO_ANSWER, engine("2 or 2", "", "how many?", "1", "2", "").search());
    }

    @Test
    public void smallNumbersCountAsWordsToo() {
        Engine engine = engine("acht beine, eight legs, 8 beine, sechs, achtung", "", "was ist 2 mal 4?", "6", "8", "10");
        assertEquals(1, engine.search());
        assertArrayEquals(new String[]{"6(1) =(1)", "8(3) =(3)", "10(0) =(0)"}, engine.getLabels());

        // Here the words are the answers, and not two notations of one number.
        assertEquals(0, engine("four is quatre, four, 4", "", "what is french for four?", "Quatre", "Vier", "Sept").search());
    }

    @Test
    public void onlyNumbersOfTheCountedNounCount() {
        String page = "ein dromedar hat einen h\u00f6cker, nur ein kleiner h\u00f6cker, zwei arten, zwei tiere, 2 kamele";
        Engine engine = engine(page, "", "Wie viele H\u00f6cker hat ein Dromedar?", "1", "2", "3");
        assertEquals(0, engine.search());
        assertArrayEquals(new String[]{"1(2) =(2)", "2(0) =(0)", "3(0) =(0)"}, engine.getLabels());

        assertEquals(1, engine("two days, two weeks, three big humps", "", "How many humps?", "2", "3", "4").search());
        assertEquals(1, engine("nur ein horn, 2 augen", "", "Wie viele H\u00f6rner hat ein Panzernashorn?", "2", "1", "3").search());
        assertEquals(0, engine("no moons, keine monde, two planets", "", "How many moons does Mercury have?", "0", "1", "2").search());
        // The noun is not there, so every number counts.
        assertEquals(2, engine("3 or 3, but not 1", "", "How many wheels does it have?", "1", "2", "3").search());
    }

    @Test
    public void largeNumbersCountInEveryNotation() {
        String page = "384.400 km, 384 400 km, 384,400 km, 1.384.400 km, in 1998 200 km";
        Engine engine = engine(page, "", "wie weit?", "384'400 km", "400 km", "200 km");
        assertEquals(0, engine.search());
        assertArrayEquals(new String[]{"384400(3) km(5) =(3)", "400(0) km(5) =(0)", "200(1) km(5) =(2)"}, engine.getLabels());
    }

    @Test
    public void decimalNumbersStayWhole() {
        assertEquals(1, engine("ein marathon: 42,195 km", "", "Wie lang ist ein Marathon?", "32", "42", "52").search());
        String page = "8,1 prozent, 19 tage, 19 jahre";
        assertEquals(1, engine(page, "", "Wie viel Prozent Mehrwertsteuer?", "7,7", "8,1", "19").search());
    }

    private static String repeat(String text, int times) {
        return String.join("", Collections.nCopies(times, text));
    }

    @Test
    public void singleLettersAndSymbolsAreCounted() {
        assertEquals(0, engine("n n n is nitrogen, k", "", "symbol of nitrogen", "N", "K", "P").search());
        assertEquals(0, engine("it is 50% or 50%, not 10", "", "how much", "50%", "10", "7").search());
        assertEquals(1, Score.count("he", "he, the, she"));
        assertEquals(0, Score.count("", "a b c"));
    }

    @Test
    public void optionThatIsInEveryTextGivesNoAnswer() {
        Engine engine = engine("a a a vitamin c, a vitamin b12 b12", "", "retinol is which vitamin?", "A", "C", "B12");
        assertEquals(Engine.NO_ANSWER, engine.search());
        assertArrayEquals(new String[]{"a =(0)", "c(1) =(1)", "b12(2) =(2)"}, engine.getLabels());
    }

    /** Pages write curly quotes, the text recognition reads both. */
    @Test
    public void curlyQuotesEqualStraightOnes() {
        String straight = "Schindler's List", curly = "Schindler\u2019s List";
        assertEquals(0, engine(curly, "", "best film?", straight, "Alien", "Jaws").search());
        assertEquals(0, engine(straight, "", "best film?", curly, "Alien", "Jaws").search());
        assertEquals("who sang \"it's\" and 'no'", new Question("Who sang \u201cIt\u2019s\u201d and \u2018No\u2019?",
                Collections.emptyList()).getText());
        for (String german : new String[]{"\u201eTell\u201c?", "\u00abTell\u00bb?", "<Tell\u00bb?"}) {
            assertEquals("\"tell\"", new Question(german, Collections.emptyList()).getText());
        }
    }

    /** A Swiss quiz writes "Strauss", most pages write a sharp s. Without hits it would be the odd one out. */
    @Test
    public void swissSpellingEqualsTheGermanOne() {
        assertEquals(1, engine("Strau\u00df, Storch", "", "Welcher Vogel ist kein Zugvogel?", "Strauss", "Adler", "Storch").search());
    }

    @Test
    public void enginesDoNotShareState() {
        Engine first = engine(null, "lion lion tiger", "which is not a cat?", "Lion", "Tiger", "Bear");
        Engine second = engine("lion lion tiger", "bear", "which cat?", "Lion", "Tiger", "Bear");
        first.search();
        assertEquals(0, second.search());
    }

    @Test
    public void refusedSearchIsRepeatedOnce() throws IOException {
        String[] refused = {"202 Accepted", "select all squares containing a duck"};
        Engine engine = new Engine(new Question("q", Arrays.asList("duck", "goose", "swan")));
        assertEquals("a goose", engine.fetch(serve(refused, new String[]{"200 OK", "a goose"}), "q"));

        // The check for robots is not a result.
        String url = serve(refused, refused, new String[]{"200 OK", "a goose"});
        assertThrows(IOException.class, () -> engine.fetch(url, "q"));
    }

    @Test
    public void menuOfCountriesIsNotAResult() throws IOException {
        String url = serve(new String[]{"200 OK", "<select><option>Peru</option></select> Bogota is in Colombia"});
        Engine engine = new Engine(new Question("q", Arrays.asList("peru", "colombia", "cuba")));
        assertEquals("Bogota is in Colombia", engine.fetch(url, "q"));
    }

    /** A web server with a status and a page for each request. */
    private static String serve(String[]... answers) throws IOException {
        ServerSocket server = new ServerSocket(0);
        new Thread(() -> {
            for (String[] answer : answers) {
                try (Socket client = server.accept()) {
                    client.getInputStream().read(new byte[4096]);
                    client.getOutputStream().write(("HTTP/1.1 " + answer[0] + "\r\nContent-Type: text/html\r\nContent-Length: "
                            + answer[1].length() + "\r\n\r\n" + answer[1]).getBytes());
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
            }
        }).start();
        return "http://localhost:" + server.getLocalPort() + "/?q=";
    }
}
