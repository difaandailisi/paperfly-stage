package cn.paperfly.workbench;

import android.content.Context;
import android.graphics.drawable.Drawable;
import android.view.Gravity;
import android.view.View;
import android.view.View.MeasureSpec;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.function.Consumer;

import cn.paperfly.workbench.DesktopSession.Snap;
import cn.paperfly.workbench.DesktopSession.Window;
import cn.paperfly.workbench.model.SnapTemplate;
import cn.paperfly.workbench.model.SnapTemplate.Slot;
import cn.paperfly.workbench.model.SnapTemplate.Template;

import static cn.paperfly.workbench.WorkbenchUi.dp;

/**
 * Snap Assist: offers vacant slots adjacent to a newly snapped window, with
 * window thumbnails rendered inside the empty slot itself (Windows 11 style).
 * Pure table query for vacancies; UI lives in the non-modal DesktopSnapOverlay.
 */
final class DesktopSnapAssist {
    private DesktopSnapAssist() {}

    static final class Candidate {
        final String id;
        final String name;
        final Drawable icon;

        Candidate(String id, String name, Drawable icon) {
            this.id = id;
            this.name = name;
            this.icon = icon;
        }
    }

    static final class Vacancy {
        final String templateId;
        final int group;
        final Slot slot;

        Vacancy(String templateId, int group, Slot slot) {
            this.templateId = templateId;
            this.group = group;
            this.slot = slot;
        }
    }

    /** Pure table query: which vacancy groups should get their own candidate strip. */
    static ArrayList<Vacancy> vacancies(DesktopSession session, Window snapped) {
        ArrayList<Vacancy> out = new ArrayList<>();
        Snap current = session.snapped(snapped);
        if (current == null || current == Snap.NONE || current.slot == null) return out;
        List<Window> windows = session.snapshot();
        Template best = null;
        int bestScore = -1;
        for (Template template : SnapTemplate.TEMPLATES) {
            boolean contains = false;
            int score = 0;
            for (Slot slot : template.slots) {
                if (slot == current.slot) contains = true;
                if (occupied(slot, session, windows)) score++;
            }
            if (contains && score > bestScore) {
                best = template;
                bestScore = score;
            }
        }
        if (best == null) return out;
        LinkedHashMap<Integer, Slot> groups = new LinkedHashMap<>();
        for (int i = 0; i < best.slots.length; i++) {
            Slot slot = best.slots[i];
            if (occupied(slot, session, windows)) continue;
            groups.putIfAbsent(best.assistGroups[i], slot);
        }
        for (java.util.Map.Entry<Integer, Slot> e : groups.entrySet()) {
            out.add(new Vacancy(best.id, e.getKey(), e.getValue()));
        }
        return out;
    }

    private static boolean occupied(Slot slot, DesktopSession session, List<Window> windows) {
        for (Window w : windows) {
            if (w.minimized) continue;
            if (session.snapped(w).slot == slot) return true;
        }
        return false;
    }

    /** Show candidate thumbnails inside the first vacant slot; callers re-invoke to fill further groups. */
    static void show(DesktopSnapOverlay overlay, DesktopSession session, Window snapped,
                     List<Candidate> candidates, Consumer<Candidate> onPick) {
        if (candidates == null || candidates.isEmpty()) return;
        ArrayList<Vacancy> vacancies = vacancies(session, snapped);
        if (vacancies.isEmpty()) return;
        Context c = overlay.getContext();
        float[] bounds = session.slotBounds(vacancies.get(0).slot);
        int x = Math.round(bounds[0]), y = Math.round(bounds[1]);
        int w = Math.max(dp(c, 80), Math.round(bounds[2] - bounds[0]));
        int h = Math.max(dp(c, 80), Math.round(bounds[3] - bounds[1]));

        LinearLayout panel = WorkbenchUi.column(c);
        panel.setGravity(Gravity.CENTER);
        panel.setPadding(dp(c, 12), dp(c, 12), dp(c, 12), dp(c, 12));
        panel.setBackground(WorkbenchUi.shape(c, 0xd911141b, 18));
        panel.setClickable(true);

        TextView heading = WorkbenchUi.text(c, "选择窗口填入空位", 12.5f, WorkbenchUi.MUTED_READABLE);
        heading.setPadding(0, 0, 0, dp(c, 10));
        panel.addView(heading, new LinearLayout.LayoutParams(-2, -2));

        int maxCols = Math.max(1, Math.min(4, (w - dp(c, 24)) / dp(c, 130)));
        int cardW = Math.min(dp(c, 148), (w - dp(c, 24) - dp(c, 8) * (maxCols - 1)) / maxCols);
        int cardH = Math.min(dp(c, 108), Math.max(dp(c, 76), h - dp(c, 64)));
        LinearLayout row = new LinearLayout(c);
        row.setGravity(Gravity.CENTER);
        int shown = 0;
        for (Candidate candidate : candidates) {
            if (shown >= maxCols * 2) break;
            View card = thumbnailCard(c, candidate, cardW, cardH);
            card.setOnClickListener(v -> {
                overlay.dismiss();
                onPick.accept(candidate);
            });
            row.addView(card, new LinearLayout.LayoutParams(cardW, cardH));
            shown++;
            if (shown % maxCols == 0 && shown < Math.min(candidates.size(), maxCols * 2)) {
                panel.addView(row, new LinearLayout.LayoutParams(-2, -2));
                WorkbenchUi.space(panel, 8);
                row = new LinearLayout(c);
                row.setGravity(Gravity.CENTER);
            }
        }
        panel.addView(row, new LinearLayout.LayoutParams(-2, -2));
        panel.measure(MeasureSpec.makeMeasureSpec(w, MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(h, MeasureSpec.AT_MOST));
        overlay.show(panel, x, y, w, Math.min(h, panel.getMeasuredHeight()));
    }

    private static View thumbnailCard(Context c, Candidate candidate, int w, int h) {
        LinearLayout card = WorkbenchUi.column(c);
        card.setGravity(Gravity.CENTER);
        card.setPadding(dp(c, 6), dp(c, 6), dp(c, 6), dp(c, 6));
        card.setBackground(WorkbenchUi.shape(c, 0x24ffffff, 10));
        card.setContentDescription("填入 " + candidate.name);

        LinearLayout titleBar = new LinearLayout(c);
        titleBar.setGravity(Gravity.CENTER_VERTICAL);
        titleBar.setPadding(dp(c, 6), 0, dp(c, 6), 0);
        titleBar.setBackground(WorkbenchUi.shape(c, 0xcc232834, 7));
        titleBar.addView(WorkbenchUi.text(c, "...", 10f, 0xaa9aa4b2), new LinearLayout.LayoutParams(-2, -2));
        card.addView(titleBar, new LinearLayout.LayoutParams(-1, dp(c, 15)));
        WorkbenchUi.space(card, 6);

        ImageView icon = new ImageView(c);
        Drawable drawable = candidate.icon;
        if (drawable != null) {
            icon.setImageDrawable(drawable.getConstantState() == null
                    ? drawable : drawable.getConstantState().newDrawable(c.getResources()).mutate());
        } else {
            icon.setImageDrawable(new WorkbenchIcon(WorkbenchIcon.Kind.APPS, WorkbenchUi.INK));
        }
        icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
        int iconSize = Math.max(dp(c, 24), Math.min(dp(c, 40), h / 3));
        card.addView(icon, new LinearLayout.LayoutParams(iconSize, iconSize, Gravity.CENTER));
        WorkbenchUi.space(card, 5);

        TextView label = WorkbenchUi.text(c, candidate.name, 11.5f, WorkbenchUi.INK);
        label.setGravity(Gravity.CENTER);
        label.setMaxLines(1);
        label.setEllipsize(android.text.TextUtils.TruncateAt.END);
        card.addView(label, new LinearLayout.LayoutParams(-1, -2));
        return card;
    }
}
