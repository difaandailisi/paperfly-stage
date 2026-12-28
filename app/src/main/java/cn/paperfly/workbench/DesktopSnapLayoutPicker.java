package cn.paperfly.workbench;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.View.MeasureSpec;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;

import java.util.List;
import java.util.function.Consumer;

import cn.paperfly.workbench.DesktopSession.Snap;
import cn.paperfly.workbench.DesktopSession.Window;
import cn.paperfly.workbench.model.SnapTemplate;
import cn.paperfly.workbench.model.SnapTemplate.Slot;
import cn.paperfly.workbench.model.SnapTemplate.Template;

import static cn.paperfly.workbench.WorkbenchUi.dp;

/**
 * Windows 11 style snap layout picker (Snap bar and Snap flyout).
 *
 * Both surfaces share {@link SnapTemplate} and render live slot occupancy. Each
 * tile is its own click target, so tapping a specific zone of a layout snaps to
 * that exact slot instead of guessing a primary slot. Rendered inside the
 * non-modal {@link DesktopSnapOverlay}; never a blocking dialog.
 */
final class DesktopSnapLayoutPicker {
    private static final int OCCUPIED = 0xcc7c5cff;
    private static final int TARGET = 0xd0a678ff;
    private static final int VACANT_STROKE = 0x55ffffff;
    private static final int GAP_DP = 3;
    private static final int CELL_W_DP = 88;
    private static final int CELL_H_DP = 56;

    private DesktopSnapLayoutPicker() {}

    /** Resolve the enum index for a template slot; templates are the single geometry source. */
    static Snap snapFor(Slot slot) {
        for (Snap snap : Snap.values()) {
            if (snap.slot == slot) return snap;
        }
        return Snap.NONE;
    }

    /** Show either the top Snap bar (horizontal) or the maximize-button Snap flyout (grid). */
    static void show(DesktopSnapOverlay overlay, DesktopSession session, Window target,
                     boolean horizontal, Consumer<Slot> onPick) {
        // Only offer templates whose every slot can actually be snapped at this size.
        List<Template> templates = session.fittingTemplates();
        if (templates.isEmpty()) return;
        Context c = overlay.getContext();
        List<Window> windows = session.snapshot();
        LinearLayout panel = new LinearLayout(c);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setBackground(WorkbenchUi.menuPanel(c, 22));
        panel.setPadding(dp(c, 8), dp(c, 8), dp(c, 8), dp(c, 8));
        int cellW = dp(c, CELL_W_DP), cellH = dp(c, CELL_H_DP);
        int cols = horizontal ? templates.size() : Math.min(3, templates.size());
        if (horizontal) {
            HorizontalScrollView strip = new HorizontalScrollView(c);
            strip.setHorizontalScrollBarEnabled(false);
            LinearLayout row = new LinearLayout(c);
            row.setGravity(Gravity.CENTER_VERTICAL);
            for (Template template : templates) {
                row.addView(templateCell(c, session, template, windows, target,
                        slot -> onPick.accept(slot)), new LinearLayout.LayoutParams(-2, -2));
            }
            strip.addView(row);
            panel.addView(strip, new LinearLayout.LayoutParams(-1, -2));
        } else {
            LinearLayout grid = new LinearLayout(c);
            grid.setOrientation(LinearLayout.VERTICAL);
            grid.setGravity(Gravity.CENTER);
            int rows = (templates.size() + 2) / 3;
            for (int r = 0; r < rows; r++) {
                LinearLayout line = new LinearLayout(c);
                line.setGravity(Gravity.CENTER);
                int start = r * 3;
                int end = Math.min(start + 3, templates.size());
                for (int i = start; i < end; i++) {
                    Template template = templates.get(i);
                    line.addView(templateCell(c, session, template, windows, target,
                            slot -> onPick.accept(slot)), new LinearLayout.LayoutParams(-2, -2));
                }
                grid.addView(line, new LinearLayout.LayoutParams(-1, -2));
                if (r < rows - 1) WorkbenchUi.space(grid, 6);
            }
            panel.addView(grid, new LinearLayout.LayoutParams(-1, -2));
        }
        int w = Math.min(overlay.getWidth() - dp(c, 24),
                cols * cellW + dp(c, 16));
        w = Math.max(dp(c, 240), w);
        panel.measure(MeasureSpec.makeMeasureSpec(w, MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(overlay.getHeight(), MeasureSpec.AT_MOST));
        int h = panel.getMeasuredHeight();
        int x, y;
        if (horizontal) {
            // Horizontally centred, anchored to the top of the work area (Snap bar).
            float[] work = session.slotBounds(SnapTemplate.FULL);
            int[] origin = DesktopSnapTrigger.topBarOrigin(overlay.getWidth(), w,
                    Math.round(work[1]), dp(c, 8), dp(c, 12));
            x = origin[0];
            y = origin[1];
        } else {
            // Snap flyout drops just below the caption buttons, aligned toward the right edge.
            y = Math.round(session.titleHeight() + dp(c, 8));
            x = Math.max(dp(c, 12), overlay.getWidth() - w - dp(c, 16));
        }
        overlay.show(panel, x, y, w, h);
    }

    /** Prefer the slot the dragged window already occupies, else the first vacant slot. */
    static Slot primarySlot(DesktopSession session, Template template, List<Window> windows, Window target) {
        Snap current = session.snapped(target);
        Slot firstVacant = null;
        for (Slot slot : template.slots) {
            if (current.slot == slot) return slot;
            if (firstVacant == null && !isOccupied(session, slot, windows, target)) firstVacant = slot;
        }
        return firstVacant != null ? firstVacant : template.slots[0];
    }

    private static boolean isOccupied(DesktopSession session, Slot slot, List<Window> windows, Window target) {
        for (Window w : windows) {
            if (w == target || w.minimized) continue;
            if (session.snapped(w).slot == slot) return true;
        }
        return false;
    }

    private static View templateCell(Context c, DesktopSession session, Template template,
                                     List<Window> windows, Window target, Consumer<Slot> onPick) {
        int w = dp(c, CELL_W_DP), h = dp(c, CELL_H_DP);
        FrameLayout icon = new FrameLayout(c);
        Slot chosen = primarySlot(session, template, windows, target);
        int gap = dp(c, GAP_DP);
        for (Slot slot : template.slots) {
            boolean occupied = isOccupied(session, slot, windows, target);
            boolean highlighted = slot == chosen;
            int fill = highlighted ? TARGET : occupied ? OCCUPIED : 0x14ffffff;
            int stroke = highlighted ? WorkbenchUi.ACCENT : occupied ? OCCUPIED : VACANT_STROKE;
            GradientDrawable shape = WorkbenchUi.shape(c, fill, 3);
            shape.setStroke(Math.max(1, dp(c, highlighted ? 1.5f : .8f)), stroke);
            View tile = new View(c);
            tile.setBackground(shape);
            int left = Math.round(slot.x0 * w) + (slot.x0 > 0 ? gap / 2 : 0);
            int top = Math.round(slot.y0 * h) + (slot.y0 > 0 ? gap / 2 : 0);
            int right = Math.round(slot.x1 * w) - (slot.x1 < 1 ? gap / 2 : 0);
            int bottom = Math.round(slot.y1 * h) - (slot.y1 < 1 ? gap / 2 : 0);
            FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(right - left, bottom - top);
            lp.leftMargin = left;
            lp.topMargin = top;
            tile.setOnClickListener(v -> onPick.accept(slot));
            icon.addView(tile, lp);
        }
        FrameLayout cell = new FrameLayout(c);
        cell.setPadding(dp(c, 8), dp(c, 7), dp(c, 8), dp(c, 7));
        cell.setFocusable(true);
        cell.setBackground(WorkbenchUi.touch(c, 0, 11));
        cell.setContentDescription("贴靠布局 " + template.id);
        cell.setOnClickListener(v -> onPick.accept(chosen));
        cell.addView(icon, new FrameLayout.LayoutParams(w, h, Gravity.CENTER));
        return cell;
    }
}
