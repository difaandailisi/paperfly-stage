package cn.paperfly.workbench;

import cn.paperfly.workbench.DesktopSession.Window;

import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.*;

public final class DesktopSessionTest {
    private final DesktopSession desk = new DesktopSession();
    private Window a, b, c;

    @Before public void open() {
        desk.viewport(1280, 844, 1);
        a = desk.add("a");
        b = desk.add("b");
        c = desk.add("c");
    }

    private static void same(StageLayout.Bounds before, Window after) {
        assertEquals(before.left, after.left, 1);
        assertEquals(before.top, after.top, 1);
        assertEquals(before.width(), after.width, 1);
        assertEquals(before.height(), after.height, 1);
    }

    @Test public void minimizedWindowHandoffIncludesHiddenSetsAndEndsOnRestoreOrRemoval() {
        assertFalse(desk.hasMinimizedWindows());
        desk.minimize(a);
        assertTrue(desk.hasMinimizedWindows());
        desk.toggleShowDesktop();
        assertTrue(desk.hasMinimizedWindows());
        desk.toggleShowDesktop();
        assertTrue(desk.hasMinimizedWindows());
        desk.raise(a);
        assertFalse(desk.hasMinimizedWindows());
        desk.minimize(b);
        desk.remove(b.id);
        assertFalse(desk.hasMinimizedWindows());
    }

    @Test public void focusAndMinimizeOnlyReorderTheStack() {
        assertSame(a, desk.front());
        assertSame(c, desk.add("c"));
        StageLayout.Bounds original = b.content();
        desk.raise(b);
        assertTrue(b.z > a.z && a.z > c.z);
        desk.minimize(b);
        assertSame(a, desk.front());
        assertFalse(desk.visible("b"));
        desk.remove("a");
        assertSame(c, desk.front());
        desk.minimize(c);
        assertNull(desk.front());
        assertFalse(desk.arrange(true));
        desk.raise(b);
        assertSame(b, desk.front());
        same(original, b);
        desk.reset();
        assertEquals(0, desk.size());
        assertNull(desk.front());
    }

    @Test public void moveAndResizeUseLastSampleAndCancelRollsBack() {
        StageLayout.Bounds original = a.content(), other = b.content();
        desk.begin(a, false, 200, 50);
        desk.drag(330, 100);
        desk.cancel();
        same(original, a);
        desk.begin(a, false, 200, 50);
        desk.drag(210, 65);
        desk.commit(321, 81);
        assertEquals(original.left + 121, a.left, .01f);
        assertEquals(original.top + 31, a.top, .01f);
        StageLayout.Bounds moved = a.content();
        desk.begin(a, true, 800, 550);
        desk.drag(301, 120);
        desk.cancel();
        same(moved, a);
        desk.begin(a, true, 800, 550);
        desk.commit(703, 600);
        assertEquals(moved.width() - 97, a.width, .01f);
        assertEquals(moved.height() + 50, a.height, .01f);
        desk.begin(a, true, 703, 600);
        desk.commit(1600, 1100);
        assertEquals(1280 - 6, a.left + a.width, .01f);
        assertEquals(844 - DesktopSession.TASKBAR_DP - 6, a.top + a.height, .01f);
        same(other, b);
    }

    @Test public void snapAndMaximizeRetainNormalGeometryAcrossRotation() {
        StageLayout.Bounds original = a.content();
        desk.begin(a, false, 120, 46);
        desk.drag(1279, 256);
        assertEquals(DesktopSession.Snap.RIGHT, desk.preview());
        desk.commit(1279, 256);
        StageLayout.Bounds right = a.content();
        assertTrue(right.left > 640);
        desk.toggleMax(a);
        assertTrue(a.maximized());
        assertEquals(0, a.left, .01f);
        assertEquals(desk.titleHeight(), a.top, .01f);
        assertEquals(1280, a.width, .01f);
        assertEquals(844 - DesktopSession.TASKBAR_DP - desk.titleHeight(), a.height, .01f);
        desk.viewport(844, 1280, 1);
        assertEquals(844, a.width, .01f);
        assertEquals(1280 - DesktopSession.TASKBAR_DP - desk.titleHeight(), a.height, .01f);
        desk.minimize(a);
        desk.raise(a);
        desk.viewport(1280, 844, 1);
        desk.toggleMax(a);
        same(right, a);
        desk.begin(a, false, 800, 20);
        desk.commit(640, 250);
        assertEquals(original.width(), a.width, 1);
        assertEquals(original.height(), a.height, 1);
        StageLayout.Bounds restored = a.content();
        desk.begin(a, false, a.left + 120, a.top - 20);
        desk.commit(560, 0);
        assertTrue(a.maximized());
        desk.toggleMax(a);
        same(restored, a);
    }

    @Test public void tileIncludesTitleAndDoesNotRestoreMinimizedApps() {
        StageLayout.Bounds original = a.content();
        desk.raise(c);
        assertTrue(desk.arrange(true));
        assertSame(c, desk.front());
        assertTrue(a.left + a.width < b.left);
        assertTrue(b.top + b.height < c.top - desk.titleHeight());
        assertTrue(c.width > a.width);
        desk.minimize(c);
        assertTrue(desk.arrange(true));
        assertFalse(desk.visible(c.id));
        assertEquals(a.height, b.height, .01f);
        assertTrue(desk.arrange(false));
        same(original, a);
    }

    @Test public void compactScreensRejectImpossibleGridAndKeepHandlesReachable() {
        desk.viewport(800, 600, 2.5f);
        StageLayout.Bounds original = a.content();
        assertFalse(desk.arrange(true));
        same(original, a);
        desk.begin(a, true, 200, 200);
        desk.commit(-500, -500);
        assertTrue(a.width >= 238 * 2.5f);
        desk.begin(a, false, 160, 140);
        desk.drag(830, 420);
        assertEquals(DesktopSession.Snap.NONE, desk.preview());
        desk.commit(830, 420);
        assertTrue(a.left + a.width > 800 && a.left <= 800 - 56 * 2.5f);
        assertTrue(a.top >= desk.titleHeight() && a.top <= 600 - DesktopSession.TASKBAR_DP * 2.5f);
    }

    @Test public void compactCascadeKeepsCaptionControlsOnScreen() {
        Window fourth = desk.add("d");
        desk.viewport(320, 480, 1);
        assertTrue(fourth.left + fourth.width <= 320);
        desk.begin(fourth, false, fourth.left + 30, fourth.top - 15);
        desk.commit(270, 220);
        assertTrue(fourth.left + fourth.width > 320);
        assertTrue(desk.arrange(false));
        assertTrue(fourth.left + fourth.width <= 320);
    }

    @Test public void overflowSurvivesReleaseCancelAndRestoreWithoutResizing() {
        float width = a.width, height = a.height;
        desk.begin(a, false, a.left + 320, a.top - 16);
        desk.commit(50, 680);
        assertEquals(-270, a.left, 1);
        assertTrue(a.top + a.height > 844);
        StageLayout.Bounds moved = a.content();
        desk.begin(a, false, 50, 680);
        desk.drag(450, 240);
        desk.cancel();
        same(moved, a);
        desk.toggleMax(a);
        desk.toggleMax(a);
        same(moved, a);
        desk.begin(a, false, 50, 680);
        desk.commit(440, 100);
        assertEquals(120, a.left, 1);
        assertEquals(width, a.width, 0);
        assertEquals(height, a.height, 0);
    }

    @Test public void showDesktopMinimizesVisibleWindowsAndRestoresOnlyThatSet() {
        desk.minimize(c);
        assertTrue(desk.toggleShowDesktop());
        assertNull(desk.front());
        assertFalse(desk.visible("a"));
        assertFalse(desk.visible("b"));
        assertFalse(desk.visible("c"));

        assertTrue(desk.toggleShowDesktop());
        assertTrue(desk.visible("a"));
        assertTrue(desk.visible("b"));
        assertFalse(desk.visible("c"));
        assertSame(a, desk.front());

        // Raising one window after Show Desktop clears the saved restore set.
        assertTrue(desk.toggleShowDesktop());
        desk.raise(c);
        assertTrue(desk.toggleShowDesktop());
        assertNull(desk.front());
        assertTrue(desk.toggleShowDesktop());
        assertTrue(desk.visible("c"));
        assertFalse(desk.visible("a"));
        assertFalse(desk.visible("b"));
    }

    @Test public void fullSnapPreviewCoversEntireWorkAreaAboveTaskbar() {
        desk.begin(a, false, 200, 100);
        desk.drag(400, 4);
        assertEquals(DesktopSession.Snap.FULL, desk.preview());
        assertEquals(0, desk.previewLeft(), .01f);
        assertEquals(0, desk.previewTop(), .01f);
        assertEquals(1280, desk.previewRight(), .01f);
        assertEquals(844 - DesktopSession.TASKBAR_DP, desk.previewBottom(), .01f);
        desk.cancel();
    }

    @Test public void halfSnapFallsBackToFlushWorkAreaOnNarrowScreenAndRestoresOnWideScreen() {
        desk.begin(a, false, 120, 46);
        desk.commit(1279, 256);
        assertFalse(a.maximized());
        assertFalse(desk.fillsWorkArea(a));
        assertTrue(a.left > 640);

        // Rotate to a narrow screen where two 238dp halves do not fit.
        desk.viewport(800, 1280, 2.5f);
        assertFalse(a.maximized());
        assertTrue(desk.fillsWorkArea(a));
        assertEquals(0, a.left, .01f);
        assertEquals(desk.titleHeight(), a.top, .01f);
        assertEquals(800, a.width, .01f);

        // Rotate back to wide landscape: original right-half snap is restored.
        desk.viewport(1280, 844, 1);
        assertFalse(desk.fillsWorkArea(a));
        assertTrue(a.left > 640);
    }

    @Test public void canceledOrRemovedGestureCannotResurrectWindow() {
        StageLayout.Bounds original = b.content();
        desk.begin(b, false, 240, 120);
        desk.drag(5, 240);
        desk.viewport(844, 1280, 1);
        desk.commit(5, 240);
        desk.viewport(1280, 844, 1);
        same(original, b);
        desk.begin(b, true, 400, 350);
        desk.drag(510, 490);
        desk.remove("b");
        desk.commit(400, 420);
        assertFalse(desk.moving());
        assertFalse(desk.visible("b"));
        assertNotSame(b, desk.add("b"));
    }

    @Test public void bottomOnlyOutlineTopPushesTopCornerRoundingAboveContentSeam() {
        assertEquals(0, DesktopSession.bottomOnlyOutlineTop(0f));
        assertEquals(0, DesktopSession.bottomOnlyOutlineTop(-2f));
        assertEquals(-12, DesktopSession.bottomOnlyOutlineTop(12f));
        assertEquals(-13, DesktopSession.bottomOnlyOutlineTop(12.2f));
        assertEquals(DesktopSession.CORNER_DP,
                StagePresentation.cardCornerRadiusDp(cn.paperfly.workbench.model.WorkspaceMode.PC_DESKTOP, false, true, false));
    }

    @Test public void resizingAndUnsnappingTrackOnlySizeChangingGestures() {
        assertFalse(desk.resizing("a"));
        assertFalse(desk.unsnapping("a"));

        // Plain move of an unsnapped window does not resize.
        desk.begin(a, false, 200, 50);
        desk.drag(260, 80);
        assertFalse(desk.resizing("a"));
        assertFalse(desk.unsnapping("a"));
        assertFalse(desk.resizing("b"));
        desk.commit(260, 80);

        // Corner resize marks only the dragged window as resizing (non-unsnapping).
        desk.begin(a, true, 800, 550);
        desk.drag(720, 480);
        assertTrue(desk.resizing("a"));
        assertFalse(desk.unsnapping("a"));
        assertFalse(desk.resizing("b"));
        desk.cancel();
        assertFalse(desk.resizing("a"));
        assertFalse(desk.unsnapping("a"));

        // Dragging a maximized window from its title bar unsnaps immediately and resizes.
        desk.toggleMax(a);
        assertTrue(a.maximized());
        desk.begin(a, false, 400, 20);
        desk.drag(440, 120);
        assertTrue(desk.resizing("a"));
        assertTrue(desk.unsnapping("a"));
        assertFalse(desk.resizing("b"));
        desk.commit(440, 120);
        assertFalse(desk.resizing("a"));
        assertFalse(desk.unsnapping("a"));

        // Dragging a left-snapped window also reports unsnapping until canceled or removed.
        desk.begin(b, false, 120, 46);
        desk.commit(4, 240);
        desk.begin(b, false, 120, 20);
        desk.drag(220, 160);
        assertTrue(desk.resizing("b"));
        assertTrue(desk.unsnapping("b"));
        desk.remove("b");
        assertFalse(desk.resizing("b"));
        assertFalse(desk.unsnapping("b"));
    }

    @Test public void leftEdgeResizeAndKeyboardSnapPreserveBoundsAndRightEdge() {
        float originalRight = b.left + b.width;
        float originalLeft = b.left;
        desk.begin(b, DesktopSession.EDGE_LEFT, originalLeft, b.top + 80);
        desk.commit(originalLeft + 60, b.top + 80);
        assertEquals(originalRight, b.left + b.width, 1f);
        assertEquals(originalLeft + 60, b.left, 1f);

        // Keyboard snap toggles left half, switches to right half, and toggles back to floating.
        assertTrue(desk.snap(b, DesktopSession.Snap.LEFT));
        assertTrue(b.left <= 8f);
        assertTrue(b.width < 700f);
        assertTrue(desk.snap(b, DesktopSession.Snap.RIGHT));
        assertTrue(b.left > 600f);
        assertTrue(desk.snap(b, DesktopSession.Snap.RIGHT));
        assertEquals(originalLeft + 60, b.left, 2f);

        // Compact screen rejects half-snap cleanly.
        desk.viewport(400, 600, 1f);
        assertFalse(desk.snap(b, DesktopSession.Snap.LEFT));
    }

    @Test public void topAndTopLeftEdgeResizeKeepBottomRightAnchored() {
        float originalBottom = b.top + b.height;
        float originalRight = b.left + b.width;
        float originalTop = b.top;
        float originalLeft = b.left;
        desk.begin(b, DesktopSession.EDGE_TOP | DesktopSession.EDGE_LEFT, originalLeft, originalTop - desk.titleHeight());
        desk.commit(originalLeft + 40, originalTop - desk.titleHeight() + 50);
        assertEquals(originalBottom, b.top + b.height, 1f);
        assertEquals(originalRight, b.left + b.width, 1f);
        assertEquals(originalTop + 50, b.top, 1f);
        assertEquals(originalLeft + 40, b.left, 1f);
    }

    @Test public void restoringTaskbarOnlyLiftsWindowsPreviouslyInsideTheScreen() {
        desk.viewport(1280, 844, 1, true);
        desk.begin(a, false, a.left + 60, a.top - 16);
        desk.commit(300, 838 - a.height - 16);
        assertEquals(838, a.top + a.height, 1);
        float height = a.height;
        desk.begin(b, false, b.left + 60, b.top - 16);
        desk.commit(350, 650);
        assertTrue(b.top + b.height > 844);
        StageLayout.Bounds overflow = b.content();

        desk.viewport(1280, 844, 1, false);
        assertEquals(844 - DesktopSession.TASKBAR_DP - 6, a.top + a.height, 1);
        assertEquals(height, a.height, 0);
        same(overflow, b);
        desk.toggleMax(a);
        desk.toggleMax(a);
        assertEquals(844 - DesktopSession.TASKBAR_DP - 6, a.top + a.height, 1);
    }

    @Test public void externalTaskbarTogglePreservesFreeWindowsAndReprojectsMaximizedWindows() {
        desk.toggleMax(a);
        StageLayout.Bounds maximized = a.content(), free = b.content();
        desk.viewport(1280, 844, 1, true);
        same(free, b);
        assertEquals(844, a.top + a.height, .01f);
        assertSame(a, desk.front());
        desk.viewport(1280, 844, 1);
        same(maximized, a);
        same(free, b);
    }

    @Test public void cornerDragPreviewsAndCommitsTheExactSnappedSlot() {
        StageLayout.Bounds original = a.content();
        desk.begin(a, false, 200, 100);
        desk.drag(5, 100);
        assertEquals(DesktopSession.Snap.QUAD_TL, desk.preview());
        assertEquals(6, desk.previewLeft(), .01f);
        assertEquals(6, desk.previewTop(), .01f);
        assertEquals(636, desk.previewRight(), .01f);
        assertEquals(394, desk.previewBottom(), .01f);
        desk.commit(5, 100);
        assertEquals(DesktopSession.Snap.QUAD_TL, desk.snapped(a));
        assertEquals(6, a.left, .01f);
        assertEquals(42, a.top, .01f);
        assertEquals(630, a.width, .01f);
        assertEquals(352, a.height, .01f);
        assertFalse(desk.fillsWorkArea(a));

        // Dragging off the edge restores the free size saved before snapping.
        desk.begin(a, false, a.left + 30, a.top - 20);
        desk.commit(400, 300);
        assertEquals(DesktopSession.Snap.NONE, desk.snapped(a));
        assertEquals(original.width(), a.width, 1);
        assertEquals(original.height(), a.height, 1);
    }

    @Test public void bottomRightCornerAndNarrowScreenFallback() {
        desk.begin(a, false, 200, 100);
        desk.drag(1275, 840);
        assertEquals(DesktopSession.Snap.QUAD_BR, desk.preview());
        assertEquals(644, desk.previewLeft(), .01f);
        assertEquals(402, desk.previewTop(), .01f);
        assertEquals(1274, desk.previewRight(), .01f);
        assertEquals(790, desk.previewBottom(), .01f);
        desk.commit(1275, 840);
        assertEquals(644, a.left, .01f);
        assertEquals(438, a.top, .01f);

        desk.viewport(800, 1280, 2.5f);
        assertTrue(desk.fillsWorkArea(a));
        assertEquals(0, a.left, .01f);
        assertEquals(800, a.width, .01f);
        desk.viewport(1280, 844, 1);
        assertEquals(644, a.left, .01f);
    }

    @Test public void thirdsAndQuarterTemplatesProjectAndReprojectAcrossRotation() {
        assertTrue(desk.snapTo(a, DesktopSession.Snap.THIRD_MID));
        assertEquals(DesktopSession.Snap.THIRD_MID, desk.snapped(a));
        assertTrue(a.left > 400 && a.left < 450);
        assertTrue(a.width > 400 && a.width < 430);
        desk.viewport(844, 1280, 1);
        assertTrue(a.left > 270 && a.left < 300);
        assertTrue(a.width > 260 && a.width < 280);
        desk.viewport(1280, 844, 1);

        assertTrue(desk.snapTo(b, DesktopSession.Snap.HALF_MID));
        assertTrue(b.left > 300 && b.left < 340);
        assertTrue(b.width > 600 && b.width < 640);
        assertEquals(DesktopSession.Snap.HALF_MID, desk.snapped(b));

        assertFalse(desk.snapTo(c, DesktopSession.Snap.NONE));
        desk.viewport(800, 600, 2.5f);
        assertFalse(desk.snapTo(c, DesktopSession.Snap.QUAD_TL));
        assertFalse(desk.snapTo(c, DesktopSession.Snap.THIRD_MID));
    }

    @Test public void templateTableIsTheSingleSourceForEnumSlotsAndAssistGroups() {
        assertEquals(9, cn.paperfly.workbench.model.SnapTemplate.TEMPLATES.length);
        for (cn.paperfly.workbench.model.SnapTemplate.Template t
                : cn.paperfly.workbench.model.SnapTemplate.TEMPLATES) {
            assertEquals(t.id, t.slots.length, t.assistGroups.length);
            for (cn.paperfly.workbench.model.SnapTemplate.Slot slot : t.slots) {
                boolean indexed = false;
                for (DesktopSession.Snap snap : DesktopSession.Snap.values()) {
                    if (snap.slot == slot) { indexed = true; break; }
                }
                assertTrue("Missing Snap index for " + slot.id, indexed);
            }
        }
        // Three equal columns: each column gets its own candidate strip when vacant.
        cn.paperfly.workbench.model.SnapTemplate.Template thirds =
                cn.paperfly.workbench.model.SnapTemplate.TEMPLATES[3];
        assertEquals("thirds", thirds.id);
        assertEquals(0, thirds.assistGroups[0]);
        assertEquals(1, thirds.assistGroups[1]);
        assertEquals(2, thirds.assistGroups[2]);
    }

    @Test public void topEdgeThirdsAndFullAndSideEdgeQuadrantsResolveFromTemplate() {
        // Top edge: left third, center full, right third.
        desk.begin(a, false, 300, 200);
        desk.drag(100, 5);
        assertEquals(DesktopSession.Snap.THIRD_LEFT, desk.preview());
        desk.commit(100, 5);
        assertEquals(DesktopSession.Snap.THIRD_LEFT, desk.snapped(a));
        assertTrue(a.left < 10 && a.width > 400 && a.width < 430);

        desk.begin(a, false, a.left + 20, a.top - 20);
        desk.drag(640, 5);
        assertEquals(DesktopSession.Snap.FULL, desk.preview());
        desk.commit(640, 5);
        assertEquals(DesktopSession.Snap.FULL, desk.snapped(a));

        desk.begin(b, false, 400, 200);
        desk.drag(1180, 5);
        assertEquals(DesktopSession.Snap.THIRD_RIGHT, desk.preview());
        desk.commit(1180, 5);
        assertEquals(DesktopSession.Snap.THIRD_RIGHT, desk.snapped(b));

        // Side edge upper/lower thirds resolve to quadrants without needing a corner hit.
        desk.begin(c, false, 400, 200);
        desk.drag(5, 100);
        assertEquals(DesktopSession.Snap.QUAD_TL, desk.preview());
        desk.drag(5, 740);
        assertEquals(DesktopSession.Snap.QUAD_BL, desk.preview());
        desk.drag(1275, 100);
        assertEquals(DesktopSession.Snap.QUAD_TR, desk.preview());
        desk.commit(1275, 100);
        assertEquals(DesktopSession.Snap.QUAD_TR, desk.snapped(c));
    }

    @Test public void snapAssistGroupsVacantSlotsFromTheTemplateTable() {
        assertTrue(desk.snapTo(a, DesktopSession.Snap.THIRD_MID));
        java.util.ArrayList<DesktopSnapAssist.Vacancy> vacancies = DesktopSnapAssist.vacancies(desk, a);
        // Three equal columns: middle snapped -> left and right are two distinct candidate strips.
        assertEquals(2, vacancies.size());
        assertEquals(DesktopSession.Snap.THIRD_LEFT.slot, vacancies.get(0).slot);
        assertEquals(DesktopSession.Snap.THIRD_RIGHT.slot, vacancies.get(1).slot);

        assertTrue(desk.snapTo(b, DesktopSession.Snap.THIRD_LEFT));
        vacancies = DesktopSnapAssist.vacancies(desk, a);
        assertEquals(1, vacancies.size());
        assertEquals(DesktopSession.Snap.THIRD_RIGHT.slot, vacancies.get(0).slot);
    }

    @Test public void edgeSnapSwitchDisablesThirdsAndQuadrantsButKeepsBasicZones() {
        desk.edgeSnapEnabled(false);
        assertFalse(desk.edgeSnapEnabled());
        desk.begin(a, false, 300, 200);
        desk.drag(100, 5);
        assertEquals(DesktopSession.Snap.FULL, desk.preview());
        desk.drag(5, 100);
        assertEquals(DesktopSession.Snap.LEFT, desk.preview());
        desk.commit(5, 400);
        assertEquals(DesktopSession.Snap.LEFT, desk.snapped(a));
    }

    @Test public void pickerEnabledReservesTopCentreWithoutTouchingEdgeSnaps() {
        desk.pickerEnabled(true);
        desk.begin(a, false, 300, 200);
        desk.drag(640, 5);
        assertEquals(DesktopSession.Snap.NONE, desk.preview());
        desk.drag(100, 5);
        assertEquals(DesktopSession.Snap.THIRD_LEFT, desk.preview());
        desk.drag(1180, 5);
        assertEquals(DesktopSession.Snap.THIRD_RIGHT, desk.preview());
        desk.drag(5, 100);
        assertEquals(DesktopSession.Snap.QUAD_TL, desk.preview());
        desk.commit(300, 200);
        assertEquals(DesktopSession.Snap.NONE, desk.snapped(a));

        desk.pickerEnabled(false);
        desk.begin(a, false, 300, 200);
        desk.drag(640, 5);
        assertEquals(DesktopSession.Snap.FULL, desk.preview());
    }

    @Test public void topCentreReservationDoesNotDependOnTitleGrabOffset() {
        desk.pickerEnabled(true);
        for (int sign : new int[]{-1, 1}) {
            float targetCenter = 640f + sign * 100f;
            float targetLeft = targetCenter - a.width / 2f;
            // Grab the left edge, middle, and right edge of the title bar. The finger
            // position changes, but the mirrored window centre must behave identically.
            for (float grab : new float[]{20f, a.width / 2f, a.width - 20f}) {
                desk.cancel();
                float leftBefore = a.left;
                float startX = leftBefore + grab;
                desk.begin(a, false, startX, 200f);
                desk.drag(startX + (targetLeft - leftBefore), 5f);
                assertEquals("mirrored top-centre window must reserve the picker regardless of grab offset",
                        DesktopSession.Snap.NONE, desk.preview());
                assertTrue(Math.abs((a.left + a.width / 2f) - 640f) <= 1280f * 0.12f);
            }
        }
        desk.cancel();
    }
}
