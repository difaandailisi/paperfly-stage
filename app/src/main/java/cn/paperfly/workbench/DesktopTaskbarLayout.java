package cn.paperfly.workbench;

import java.util.List;
import java.util.function.ToIntFunction;

/** Space for the optional PC status, in measured pixels on the current output. */
final class DesktopTaskbarLayout {
    static final int COMPACT_BUTTON_DP = 31;
    static final int COMPACT_TASK_DP = 34;

    // Leave one task reachable; additional running and pinned icons scroll.
    static int trayBudget(int width, int margins, int controls, int firstTask) {
        return Math.max(0, width - margins - controls - firstTask);
    }

    // The bell sits beside the clock on wide screens and below it on narrow ones.
    static int clockLines(boolean wide, int height, int time, int date, int bell) {
        if (!wide) return time + bell <= height ? 1 : 0;
        if (time > height) return 0;
        return time + date <= height ? 2 : 1;
    }

    enum Status { HIDDEN, TITLE, COUNT, FULL }

    private DesktopTaskbarLayout() {}

    static Status status(int available, int height, int titleWidth, int titleHeight,
                         int subtitleHeight, int countWidth, int fullWidth) {
        if (titleWidth > available || titleHeight > height) return Status.HIDDEN;
        if (titleHeight + subtitleHeight > height || countWidth > available) return Status.TITLE;
        return fullWidth <= available ? Status.FULL : Status.COUNT;
    }

    /** User-configured status line: either the full composed text or the Start icon only. */
    static Status status(int available, int height, int titleWidth, int titleHeight,
                         int subtitleHeight, int textWidth, boolean showText) {
        if (titleWidth > available || titleHeight > height) return Status.HIDDEN;
        if (!showText || titleHeight + subtitleHeight > height || textWidth > available) return Status.TITLE;
        return Status.FULL;
    }

    /** Whether the Start icon and one status line fit vertically in the given budget. */
    static boolean statusZoneVisible(int available, int height, int titleWidth, int titleHeight,
                                     int subtitleHeight) {
        return titleWidth <= available && titleHeight <= height
                && titleHeight + subtitleHeight <= height;
    }

    /**
     * Fit status segments in priority order: keep each field's full text when it
     * fits, compact it when tight, and drop only the fields that cannot fit.
     * Never hides the whole line just because one optional field is too wide.
     */
    static String fitStatus(int available, List<DesktopStatusPreferences.Segment> segments,
                            ToIntFunction<String> measure) {
        if (available <= 0 || segments == null || measure == null) return "";
        StringBuilder out = new StringBuilder();
        for (DesktopStatusPreferences.Segment segment : segments) {
            String chosen = null;
            if (segment.full != null && !segment.full.isEmpty()) {
                String candidate = out.length() == 0 ? segment.full : out + " · " + segment.full;
                if (measure.applyAsInt(candidate) <= available) chosen = candidate;
            }
            if (chosen == null && segment.compact != null && !segment.compact.isEmpty()
                    && !segment.compact.equals(segment.full)) {
                String candidate = out.length() == 0 ? segment.compact : out + " · " + segment.compact;
                if (measure.applyAsInt(candidate) <= available) chosen = candidate;
            }
            if (chosen != null) {
                out.setLength(0);
                out.append(chosen);
            }
        }
        return out.toString();
    }

    // Keep the task buttons reachable before granting space to power and temperature.
    static int leftBudget(int width, int tray, int margins, int buttons, int taskSlot, int tasks) {
        int remaining = width - tray - margins - buttons - Math.min(3, tasks) * taskSlot;
        return Math.max(0, Math.min(width / 4, remaining));
    }

    /** Width of the Add/Arrange centre controls; the single Start entry lives on the left. */
    static int fixedControls(float density, int actionDp, boolean compact, int iconCount) {
        int button = Math.round((compact ? COMPACT_BUTTON_DP : actionDp) * density);
        int margin = Math.max(1, Math.round(density));
        int controls = 2 * button + 4 * margin;
        if (iconCount > 0 && !compact) controls += margin + 2 * Math.round(4 * density);
        return controls;
    }

    /** Minimum width of the right-hand tray before optional clock digits are considered. */
    static int trayMinimum(float density, int actionDp, boolean compact) {
        int base = 2 * Math.round(22 * density) + Math.round(38 * density)
                + Math.round(3 * density) + Math.round(actionDp * density)
                + Math.round(2 * density) + Math.round(12 * density);
        return compact ? base : base + 2 * Math.round(7 * density);
    }

    /** Shared left/centre placement for the task button group, never overlapping either edge zone. */
    static int centerLeft(boolean alignLeft, int width, int leftEnd, int rightStart, int cw, int gap) {
        int minLeft = leftEnd;
        int maxLeft = Math.max(minLeft, rightStart - gap - cw);
        if (alignLeft) return minLeft;
        return Math.max(minLeft, Math.min((width - cw) / 2, maxLeft));
    }
}
