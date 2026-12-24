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

import android.app.Application;
import android.content.Context;
import android.os.Looper;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.android.controller.ServiceController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.Implementation;
import org.robolectric.annotation.Implements;
import org.robolectric.shadow.api.Shadow;
import org.robolectric.shadows.ShadowAccessibilityNodeInfo;
import org.robolectric.shadows.ShadowPausedAsyncTask;
import org.robolectric.shadows.ShadowToast;
import org.robolectric.shadows.ShadowWindowManagerImpl;
import org.xmlpull.v1.XmlPullParser;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;

import ai.loko.hk.ui.answers.Engine;
import ai.loko.hk.ui.model.Question;
import ai.loko.hk.ui.services.Floating;
import ui.R;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.robolectric.Shadows.shadowOf;

@RunWith(RobolectricTestRunner.class)
@Config(shadows = {AccessibilityTest.FakeEngine.class, AccessibilityTest.FakeScreen.class})
public class AccessibilityTest {

    private final Accessibility service = Robolectric.buildService(Accessibility.class).create().get();
    private ServiceController<Floating> window;

    @Before
    public void setUp() {
        Floating.question = null;
        window = Robolectric.buildService(Floating.class).create();
        ShadowPausedAsyncTask.overrideExecutor(Runnable::run);
        FakeEngine.asked.clear();
    }

    @Test
    public void readsEveryAppOfTheList() {
        for (Map.Entry<String, String[]> app : Accessibility.VIEW_IDS.entrySet()) {
            FakeEngine.asked.clear();
            Floating.question = "";
            service.onAccessibilityEvent(event(app.getKey(), app.getValue(), "Which planet?", "Venus", "Mars", "Pluto"));
            assertEquals(app.getKey(), Arrays.asList("which planet: [venus, mars, pluto]"), FakeEngine.asked);
            shadowOf(Looper.getMainLooper()).idle(); // the search is over, so the next app starts its own
        }
    }

    @Test
    public void ignoresAScreenWithoutQuestionOrOptions() {
        String app = "com.prodege.swagiq";
        String[] ids = Accessibility.VIEW_IDS.get(app);
        service.onAccessibilityEvent(event(app, new String[]{"title", ids[1]}, "Play now", "Venus", "Mars", "Pluto"));
        assertNull(ShadowToast.getLatestToast());
        service.onAccessibilityEvent(event(app, ids, "Which planet?", "Venus", "Mars"));
        assertNotNull(ShadowToast.getLatestToast());
        assertEquals(new ArrayList<>(), FakeEngine.asked);

        // The quiz takes the options away when the time is up. The answer is there, so this is no error.
        service.onAccessibilityEvent(event(app, ids, "Which planet?", "Venus", "Mars", "Pluto"));
        ShadowToast.reset();
        service.onAccessibilityEvent(event(app, ids, "Which planet?", "Venus", "Mars"));
        assertNull(ShadowToast.getLatestToast());
    }

    @Test
    public void searchesOnlyOncePerQuestion() {
        for (int i = 0; i < 2; i++) service.onAccessibilityEvent(event("Which planet?"));
        assertEquals(1, FakeEngine.asked.size());
        service.onAccessibilityEvent(event("Which star?"));
        assertEquals(2, FakeEngine.asked.size());

        shadowOf(Looper.getMainLooper()).idle(); // the answer is there, so a tap asks again
        tapGetAnswer();
        for (int i = 0; i < 2; i++) service.onAccessibilityEvent(event("Which star?"));
        assertEquals(3, FakeEngine.asked.size());
    }

    /** "Which word is right?" can come twice, and some options appear a moment after the question. */
    @Test
    public void otherOptionsAreAnotherQuestion() {
        String app = "com.prodege.swagiq";
        service.onAccessibilityEvent(event("Which word is right?"));
        service.onAccessibilityEvent(event(app, Accessibility.VIEW_IDS.get(app), "Which word is right?", "Sun", "Moon", "Star"));
        assertEquals(Arrays.asList("which word is right: [venus, mars, pluto]", "which word is right: [sun, moon, star]"),
                FakeEngine.asked);

        shadowOf(Looper.getMainLooper()).idle(); // both searches end, but the first one is out of date
        assertNotNull(shadowOf(service).getNextStartedService());
        assertNull(shadowOf(service).getNextStartedService());
    }

    @Test
    public void tapDuringTheSearchWaitsForItsResult() {
        service.onAccessibilityEvent(event("Which planet?"));
        tapGetAnswer();
        service.onAccessibilityEvent(event("Which planet?")); // before the result
        shadowOf(Looper.getMainLooper()).idle();
        assertEquals("search", shadowOf(service).getNextStartedService().getAction());

        service.onAccessibilityEvent(event("Which star?"));
        tapGetAnswer();
        shadowOf(Looper.getMainLooper()).idle();
        assertEquals("search", shadowOf(service).getNextStartedService().getAction());
        service.onAccessibilityEvent(event("Which star?")); // after the result
        assertEquals(2, FakeEngine.asked.size());
    }

    @Test
    public void closedWindowStaysClosed() {
        service.onAccessibilityEvent(event("Which planet?"));
        shadowOf(Looper.getMainLooper()).idle();
        assertEquals("search", shadowOf(service).getNextStartedService().getAction());

        service.onAccessibilityEvent(event("Which star?"));
        window.destroy();
        shadowOf(Looper.getMainLooper()).idle(); // now the answer is there
        service.onAccessibilityEvent(event("Which moon?"));
        shadowOf(Looper.getMainLooper()).idle();
        assertNull(shadowOf(service).getNextStartedService());
        assertEquals(2, FakeEngine.asked.size());
    }

    /** The system only sends events of the apps in the xml file. */
    @Test
    public void bothListsNameTheSameApps() throws Exception {
        Application app = RuntimeEnvironment.getApplication();
        XmlPullParser xml = app.getResources().getXml(R.xml.accessibilty);
        while (xml.next() != XmlPullParser.START_TAG) ;
        String names = xml.getAttributeValue("http://schemas.android.com/apk/res/android", "packageNames");
        assertEquals(Accessibility.VIEW_IDS.keySet(), new HashSet<>(Arrays.asList(names.split(","))));
    }

    private void tapGetAnswer() {
        WindowManager windows = (WindowManager) window.get().getSystemService(Context.WINDOW_SERVICE);
        Shadow.<ShadowWindowManagerImpl>extract(windows).getViews().get(0).findViewById(R.id.getanswer1).performClick();
    }

    private static AccessibilityEvent event(String question) {
        String app = "com.prodege.swagiq";
        return event(app, Accessibility.VIEW_IDS.get(app), question, "Venus", "Mars", "Pluto");
    }

    /** The app opens a window that shows these texts. */
    private static AccessibilityEvent event(String app, String[] ids, String... texts) {
        FakeScreen.prefix = app + ":id/";
        FakeScreen.ids = ids;
        FakeScreen.texts = texts;
        AccessibilityEvent event = AccessibilityEvent.obtain(AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED);
        event.setPackageName(app);
        shadowOf(event).setSourceNode(AccessibilityNodeInfo.obtain());
        return event;
    }

    /** Robolectric cannot search for a view id. */
    @Implements(AccessibilityNodeInfo.class)
    public static class FakeScreen extends ShadowAccessibilityNodeInfo {
        static String prefix;
        static String[] ids, texts;

        @Implementation
        protected List<AccessibilityNodeInfo> findAccessibilityNodeInfosByViewId(String id) {
            List<AccessibilityNodeInfo> found = new ArrayList<>();
            for (int i = 0; i < texts.length; i++) {
                if (!id.equals(prefix + ids[Math.min(i, ids.length - 1)])) continue;
                AccessibilityNodeInfo node = AccessibilityNodeInfo.obtain();
                node.setText(texts[i]);
                found.add(node);
            }
            return found;
        }
    }

    /** Remembers the questions instead of asking the web. */
    @Implements(Engine.class)
    public static class FakeEngine {
        static final List<String> asked = new ArrayList<>();

        @Implementation
        protected void __constructor__(Question question) {
            asked.add(question.getText() + ": " + question.getOptions());
        }

        @Implementation
        protected int search() {
            return 1;
        }

        @Implementation
        protected String[] getLabels() {
            return new String[]{"venus", "mars", "pluto"};
        }
    }
}
