package cn.paperfly.workbench;

import org.junit.Test;

import static cn.paperfly.workbench.DesktopTaskbarLayout.Status.*;
import static cn.paperfly.workbench.DesktopTaskbarLayout.*;
import static org.junit.Assert.*;

public final class DesktopTaskbarLayoutTest {
    @Test public void powerGivesWayToCountThenTitleWithoutWrapping() {
        assertEquals(FULL, status(148, 34, 40, 13, 12, 64, 148));
        assertEquals(COUNT, status(147, 34, 40, 13, 12, 64, 148));
        assertEquals(TITLE, status(63, 34, 40, 13, 12, 64, 148));
        assertEquals(HIDDEN, status(39, 34, 40, 13, 12, 64, 148));
    }

    @Test public void largeFontsAndShortBarsDoNotClipSecondLine() {
        assertEquals(FULL, status(280, 34, 60, 18, 16, 90, 230));
        assertEquals(TITLE, status(280, 33, 60, 18, 16, 90, 230));
        assertEquals(HIDDEN, status(280, 17, 60, 18, 16, 90, 230));
    }

    @Test public void reserveControlsAndUpToThreeTaskSlotsAtAnyDensity() {
        for (int density : new int[] {1, 2, 3}) {
            assertEquals(0, leftBudget(360*density, 110*density, 20*density, 131*density, 46*density, 6));
            assertEquals(101*density, leftBudget(540*density, 150*density, 20*density, 131*density, 46*density, 12));
            assertEquals(135*density, leftBudget(540*density, 150*density, 20*density, 122*density, 46*density, 0));
        }
    }

    @Test public void wideBarsKeepLargeTimeWhenOnlyTheDateMustYield() {
        assertEquals(2, clockLines(true, 38, 20, 18, 18));
        assertEquals(1, clockLines(true, 38, 24, 19, 18));
        assertEquals(0, clockLines(true, 38, 39, 22, 18));
        assertEquals(1, clockLines(false, 38, 20, 18, 18));
        assertEquals(0, clockLines(false, 38, 21, 18, 18));
    }

    @Test public void narrowBarsKeepBothSystemPanelsDesktopAndOneTaskReachable() {
        for (float d : new float[]{1f, 1.25f, 1.5f, 2f, 2.75f, 4f}) {
            int slot = Math.round(42*d) + 2*Math.round(2*d);
            int regular = fixedControls(d, 38, false, 1);
            int margins = 2*(Math.round(6*d) + Math.round(4*d));
            int tray = trayMinimum(d, 38, false);
            for (int width : new int[]{250, 280, 320}) {
                int pixels = Math.round(width*d);
                int budget = trayBudget(pixels, margins, regular, slot);
                boolean compact = budget < tray;
                if (compact) {
                    int compactSlot = Math.round(COMPACT_TASK_DP*d) + 2*Math.round(2*d);
                    // Compact mode floors the tray budget so the system tray never clips.
                    budget = Math.max(tray, trayBudget(pixels, 2*Math.round(2*d) + Math.round(4*d),
                            fixedControls(d, 38, true, 1), compactSlot));
                }
                assertTrue(budget >= trayMinimum(d, 38, compact));
            }
        }
    }

    @Test public void alignmentDefaultsToCentreAndPersistsLeft() {
        assertEquals("居中", DesktopTaskbarAlignment.label(null));
        assertEquals("居中", DesktopTaskbarAlignment.label("UNKNOWN"));
        assertEquals("靠左", DesktopTaskbarAlignment.label(DesktopTaskbarAlignment.LEFT_NAME));
        assertTrue(DesktopTaskbarAlignment.isLeft(DesktopTaskbarAlignment.LEFT_NAME));
        assertFalse(DesktopTaskbarAlignment.isLeft(DesktopTaskbarAlignment.CENTER_NAME));
    }

    @Test public void centreAlignmentStaysCenteredWithoutOverlappingZones() {
        int width = 2136, leftEnd = 260, rightStart = 1800, cw = 600, gap = 12;
        assertEquals((width - cw) / 2, centerLeft(false, width, leftEnd, rightStart, cw, gap));
        int squeezedRight = 1600, wide = 1200;
        assertEquals(squeezedRight - gap - wide,
                centerLeft(false, width, leftEnd, squeezedRight, wide, gap));
        assertEquals(leftEnd, centerLeft(false, width, leftEnd, 1400, wide, gap));
    }

    @Test public void leftAlignmentHugsTheStatusWidgetOnAnyScreenWidth() {
        for (int width : new int[]{800, 1280, 2136, 3200}) {
            int leftEnd = width / 12, rightStart = width - width / 5, cw = width / 4;
            assertEquals(leftEnd, centerLeft(true, width, leftEnd, rightStart, cw, 12));
        }
    }

    private static final String COUNT_TEXT = "1 窗可见";
    private static final String POWER_TEXT = "-0.3W · 17.0°C";
    private static final String NETWORK_TEXT = "↓12 KB/s ↑4 KB/s";
    private static final java.util.function.ToIntFunction<String> MEASURE = s -> s.length() * 8;

    private static String fit(DesktopStatusPreferences.Options options, int budget) {
        return fitStatus(budget, DesktopStatusPreferences.segments(options, COUNT_TEXT, POWER_TEXT, NETWORK_TEXT), MEASURE);
    }

    @Test public void allThreeOnDegradesPiecewiseInsteadOfGoingBlank() {
        DesktopStatusPreferences.Options all = new DesktopStatusPreferences.Options(true, true, true);
        // Portrait phone: all three full strings need 328px; narrow budgets still keep data.
        assertEquals(COUNT_TEXT, fit(all, 70));
        assertEquals(COUNT_TEXT, fit(all, 40));
        assertEquals("", fit(all, 20));
        assertEquals(COUNT_TEXT + " · -0.3W", fit(all, 104));
        assertEquals(COUNT_TEXT + " · -0.3W · ↓12K", fit(all, 160));
        assertEquals(COUNT_TEXT + " · " + POWER_TEXT + " · " + NETWORK_TEXT, fit(all, 328));
        assertTrue(statusZoneVisible(40, 82, 40, 35, 26));
        assertFalse(statusZoneVisible(39, 82, 40, 35, 26));
        assertFalse(statusZoneVisible(40, 60, 40, 35, 26));
    }

    @Test public void eachSingleToggleShowsItsOwnFieldOnNarrowBars() {
        assertEquals(COUNT_TEXT, fit(new DesktopStatusPreferences.Options(true, false, false), 40));
        assertEquals("-0.3W", fit(new DesktopStatusPreferences.Options(false, true, false), 40));
        assertEquals(POWER_TEXT, fit(new DesktopStatusPreferences.Options(false, true, false), 112));
        assertEquals("↓12K", fit(new DesktopStatusPreferences.Options(false, false, true), 32));
        assertEquals(NETWORK_TEXT, fit(new DesktopStatusPreferences.Options(false, false, true), 128));
        assertEquals("", fit(new DesktopStatusPreferences.Options(false, false, false), 328));
    }
}
