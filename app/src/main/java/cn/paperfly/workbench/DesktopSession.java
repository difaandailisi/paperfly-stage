package cn.paperfly.workbench;

import cn.paperfly.workbench.model.SnapTemplate;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;

/** Session-only PC desktop. The stacking order is independent of card and taskbar order. */
final class DesktopSession {
    static final int MIN_WIDTH_DP = 238;
    private static final int MIN_CONTENT_HEIGHT_DP = 128;
    static final int TITLE_DP = 36;
    static final int CORNER_DP = 12;
    static final int TASKBAR_DP = 48;
    static final int EDGE_NONE = 0;
    static final int EDGE_LEFT = 1;
    static final int EDGE_RIGHT = 1 << 1;
    static final int EDGE_BOTTOM = 1 << 2;
    static final int EDGE_TOP = 1 << 3;
    /** Type-safe index into {@link SnapTemplate}. Every slot's geometry lives in the template table. */
    enum Snap {
        NONE(null),
        LEFT(SnapTemplate.LEFT),
        RIGHT(SnapTemplate.RIGHT),
        FULL(SnapTemplate.FULL),
        QUAD_TL(SnapTemplate.QUAD_TL),
        QUAD_TR(SnapTemplate.QUAD_TR),
        QUAD_BL(SnapTemplate.QUAD_BL),
        QUAD_BR(SnapTemplate.QUAD_BR),
        THIRD_LEFT(SnapTemplate.THIRD_LEFT),
        THIRD_MID(SnapTemplate.THIRD_MID),
        THIRD_RIGHT(SnapTemplate.THIRD_RIGHT),
        QUARTER_LEFT(SnapTemplate.QUARTER_LEFT),
        HALF_MID(SnapTemplate.HALF_MID),
        QUARTER_RIGHT(SnapTemplate.QUARTER_RIGHT),
        LEFT_TOP_QUARTER(SnapTemplate.LEFT_TOP_QUARTER),
        LEFT_BOTTOM_QUARTER(SnapTemplate.LEFT_BOTTOM_QUARTER),
        RIGHT_TOP_QUARTER(SnapTemplate.RIGHT_TOP_QUARTER),
        RIGHT_BOTTOM_QUARTER(SnapTemplate.RIGHT_BOTTOM_QUARTER),
        TOP_HALF(SnapTemplate.TOP_HALF),
        BOTTOM_HALF(SnapTemplate.BOTTOM_HALF),
        TOP_LEFT_QUARTER(SnapTemplate.TOP_LEFT_QUARTER),
        TOP_RIGHT_QUARTER(SnapTemplate.TOP_RIGHT_QUARTER),
        BOTTOM_LEFT_QUARTER(SnapTemplate.BOTTOM_LEFT_QUARTER),
        BOTTOM_RIGHT_QUARTER(SnapTemplate.BOTTOM_RIGHT_QUARTER);

        final SnapTemplate.Slot slot;
        Snap(SnapTemplate.Slot slot) { this.slot = slot; }
    }

    /** Offset the round-rect outline top above y=0 so app top corners stay flush against the title bar. */
    static int bottomOnlyOutlineTop(float radius) {
        return radius > 0f ? -(int) Math.ceil(radius) : 0;
    }

    static final class Window {
        final String id;
        // Content bounds in scene pixels, shared by the app, its frame and input.
        float left, top, width, height;
        int z;
        boolean minimized;
        private boolean locked;
        // Content aspect only. Snapping/maximizing temporarily overrides the free geometry.
        private float aspect;
        private float minWidthDp, minHeightDp;
        private Placement previous;
        boolean locked() { return locked; }
        boolean canRestoreSize() { return previous != null; }
        private float x, y, w, h; // normal outer bounds as fractions of the work area
        private Snap snap = Snap.NONE, beforeMax = Snap.NONE;

        Window(String id) { this.id = id; }
        boolean maximized() { return snap == Snap.FULL; }
        StageLayout.Bounds content() {
            return new StageLayout.Bounds(left, top, left + width, top + height);
        }

        // The service requires at least 320px on both axes. Plan the buffer at a
        // uniform scale so a single clamped axis cannot stretch the visible app.
        StageLayout.Bounds canvasBounds() {
            float shortSide = Math.min(width, height);
            if (shortSide >= 320) return content();
            float scale = 320f / Math.max(1, shortSide);
            return new StageLayout.Bounds(0, 0, Math.round(width * scale), Math.round(height * scale));
        }
    }

    private static final class Placement {
        final float x, y, w, h, aspect, minWidthDp, minHeightDp;
        Placement(Window window) {
            x = window.x;
            y = window.y;
            w = window.w;
            h = window.h;
            aspect = window.aspect;
            minWidthDp = window.minWidthDp;
            minHeightDp = window.minHeightDp;
        }
    }

    private final Map<String, Window> windows = new LinkedHashMap<>();
    private final ArrayList<Window> stack = new ArrayList<>();
    private final ArrayList<String> desktopHidden = new ArrayList<>();
    private float dp = 1, margin, areaW = 1, areaH = 2, workH = 2, title = 1;
    private int sceneW, sceneH;
    private boolean taskbarHidden;
    private Window held, pinned;
    private float downX, downY, initialX, initialY, initialW, initialH;
    private boolean unsnapping;
    private int resizeEdges;
    private Snap preview = Snap.NONE;
    /** When off, thirds and quadrants are disabled; original top-maximize and side-half zones stay. */
    private boolean edgeSnapEnabled = true;
    /** When on, the top-centre band is reserved for the layout picker instead of full maximize. */
    private boolean pickerEnabled;

    Window get(String id) { return windows.get(id); }
    /** Stack order snapshot for pickers and Snap Assist; never called on the drag hot path. */
    ArrayList<Window> snapshot() { return new ArrayList<>(stack); }
    boolean fillsWorkArea(Window window) {
        return window != null && (window.snap == Snap.FULL
                || (window.snap != Snap.NONE && !slotFits(window.snap.slot)));
    }
    // Snapping temporarily overrides the locked content ratio. Drag the title to restore it.
    boolean canResize(Window window) {
        return window != null && !window.minimized && !fillsWorkArea(window)
                && (!window.locked || window.snap == Snap.NONE);
    }
    boolean visible(String id) {
        Window window = get(id);
        return window != null && !window.minimized;
    }
    boolean hasMinimizedWindows() {
        for (Window window : stack) if (window.minimized) return true;
        return false;
    }
    int size() { return stack.size(); }
    float titleHeight() { return title; }
    boolean moving() { return held != null; }
    boolean resizing(String id) { return held != null && held.id.equals(id) && (resizeEdges != EDGE_NONE || unsnapping); }
    boolean unsnapping(String id) { return held != null && held.id.equals(id) && unsnapping; }
    Snap preview() { return preview; }
    void edgeSnapEnabled(boolean enabled) { this.edgeSnapEnabled = enabled; }
    boolean edgeSnapEnabled() { return edgeSnapEnabled; }
    void pickerEnabled(boolean enabled) { this.pickerEnabled = enabled; }
    boolean pickerEnabled() { return pickerEnabled; }
    // Keyboard focus follows activation order. Only the rendered Z order changes when pinned.
    boolean pinned(Window window) { return window != null && window == pinned; }
    void togglePin(Window window) {
        pinned = pinned == window ? null : window;
        reindex();
    }

    Window front() {
        for (int i = stack.size() - 1; i >= 0; i--) {
            Window window = stack.get(i);
            if (!window.minimized) return window;
        }
        return null;
    }

    void viewport(int width, int height, float density) {
        viewport(width, height, density, false);
    }

    void viewport(int width, int height, float density, boolean hideTaskbar) {
        if (width <= 0 || height <= 0 || density <= 0) return;
        boolean sameScreen = width == sceneW && height == sceneH && dp == density;
        if (sameScreen && taskbarHidden == hideTaskbar) return;
        cancel();
        float previousWorkH = workH;
        taskbarHidden = hideTaskbar;
        sceneW = width;
        sceneH = height;
        dp = density;
        margin = Math.min(Math.round(6 * dp), Math.min(width, height) * .04f);
        workH = Math.max(2, height - (hideTaskbar ? 0 : Math.round(TASKBAR_DP * dp)));
        areaW = Math.max(1, width - margin * 2);
        areaH = Math.max(2, workH - margin * 2);
        title = Math.min(Math.round(TITLE_DP * dp), areaH * .4f);
        for (Window window : stack) {
            // A taskbar toggle should never resize a free window that still fits.
            if (sameScreen && window.snap == Snap.NONE) {
                boolean fitBefore = window.top + window.height <= previousWorkH;
                if (window.aspect > 0)
                    fitAspect(window, window.left, window.top - title, window.width, window.height);
                else position(window, window.left, window.top - title, window.width, window.height + title);
                if (!hideTaskbar && fitBefore)
                    window.top = Math.min(window.top, margin + areaH - window.height);
                remember(window);
            } else project(window);
        }
    }

    Window add(String id) {
        Window window = windows.get(id);
        if (window == null) {
            desktopHidden.clear();
            window = new Window(id);
            cascade(window, stack.size());
            windows.put(id, window);
            stack.add(0, window);
            reindex();
        }
        return window;
    }

    void remove(String id) {
        Window window = windows.remove(id);
        if (window == null) return;
        if (held == window) cancel();
        if (pinned == window) pinned = null;
        desktopHidden.remove(id);
        stack.remove(window);
        reindex();
    }

    void reset() {
        cancel();
        desktopHidden.clear();
        pinned = null;
        stack.clear();
        windows.clear();
    }

    void raise(Window window) {
        desktopHidden.clear();
        window.minimized = false;
        if (stack.get(stack.size() - 1) == window) return;
        stack.remove(window);
        stack.add(window);
        reindex();
    }

    private void reindex() {
        int z = 0;
        for (int i = 0; i < stack.size(); i++) {
            Window window = stack.get(i);
            window.z = window == pinned ? stack.size() - 1 : z++;
        }
    }

    void minimize(Window window) {
        if (held == window) cancel();
        desktopHidden.clear();
        if (pinned == window) togglePin(window);
        window.minimized = true;
    }

    /** Windows-style Show Desktop: minimize all visible windows, or restore the last hidden set. */
    boolean toggleShowDesktop() {
        cancel();
        if (stack.isEmpty()) return false;
        if (front() != null) {
            desktopHidden.clear();
            for (Window window : stack) {
                if (!window.minimized) {
                    desktopHidden.add(window.id);
                    window.minimized = true;
                }
            }
            return !desktopHidden.isEmpty();
        }
        boolean restored = false;
        if (!desktopHidden.isEmpty()) {
            for (String id : desktopHidden) {
                Window window = windows.get(id);
                if (window != null && window.minimized) {
                    window.minimized = false;
                    restored = true;
                }
            }
            desktopHidden.clear();
        }
        if (!restored) {
            for (Window window : stack) {
                if (window.minimized) {
                    window.minimized = false;
                    restored = true;
                }
            }
        }
        return restored;
    }

    void toggleMax(Window window) {
        cancel();
        raise(window);
        if (window.maximized()) window.snap = window.beforeMax;
        else {
            window.beforeMax = window.snap;
            window.snap = Snap.FULL;
        }
        project(window);
    }

    /** Keyboard-friendly snap (e.g. Alt+Left/Right/Up) that stays within work area bounds. */
    boolean snap(Window window, Snap target) {
        if (window == null || target == null) return false;
        if (target != Snap.FULL && !slotFits(target.slot)) return false;
        cancel();
        raise(window);
        if (target == Snap.FULL) {
            if (!window.maximized()) {
                window.beforeMax = window.snap;
                window.snap = Snap.FULL;
                project(window);
                return true;
            }
            return false;
        }
        if (window.snap == target) {
            window.snap = Snap.NONE;
        } else {
            window.snap = target;
        }
        project(window);
        return true;
    }

    /** Absolute snap used by the layout picker; never toggles an already occupied slot. */
    boolean snapTo(Window window, Snap target) {
        if (window == null || target == null || target == Snap.NONE) return false;
        if (target != Snap.FULL && !slotFits(target.slot)) return false;
        cancel();
        raise(window);
        if (target != Snap.FULL) window.beforeMax = window.snap;
        window.snap = target;
        project(window);
        return true;
    }

    Snap snapped(Window window) {
        return window == null ? Snap.NONE : window.snap;
    }

    /** Pixel bounds {left, top, right, bottom} of a template slot, for non-modal snap UI only. */
    float[] slotBounds(SnapTemplate.Slot slot) {
        float halfGap = gap() / 2;
        return new float[]{
                margin + slot.x0 * areaW + (slot.x0 > 0 ? halfGap : 0),
                margin + slot.y0 * areaH + (slot.y0 > 0 ? halfGap : 0),
                margin + slot.x1 * areaW - (slot.x1 < 1 ? halfGap : 0),
                margin + slot.y1 * areaH - (slot.y1 < 1 ? halfGap : 0)
        };
    }

    private float minWidth() { return Math.min(areaW, MIN_WIDTH_DP * dp); }
    private float minHeight() { return Math.min(areaH, title + MIN_CONTENT_HEIGHT_DP * dp); }
    private float minWidth(Window window) { return Math.min(areaW, window.minWidthDp * dp); }
    private float minHeight(Window window) { return Math.min(areaH, title + window.minHeightDp * dp); }
    private float gap() { return Math.round(8 * dp); }
    private boolean slotFits(SnapTemplate.Slot slot) {
        if (slot == null) return false;
        if (slot == SnapTemplate.FULL) return true;
        return SnapTemplate.slotWidth(slot, areaW, gap()) >= minWidth()
                && SnapTemplate.slotHeight(slot, areaH, gap()) >= minHeight();
    }
    private static float limit(float value, float min, float max) {
        return Math.max(min, Math.min(value, max));
    }

    private void cascade(Window window, int index) {
        float step = index % 4;
        window.x = .035f + step * .11f;
        // Leave the titles of rear windows exposed, even with the first app in front.
        window.y = .185f - step * .06f;
        window.minWidthDp = MIN_WIDTH_DP;
        window.minHeightDp = MIN_CONTENT_HEIGHT_DP;
        window.w = .60f;
        window.h = .69f;
        window.snap = Snap.NONE;
        project(window);
    }

    private void project(Window window) {
        if (window.snap == Snap.NONE) {
            projectFree(window);
        } else if (window.snap == Snap.FULL) {
            projectFull(window);
        } else {
            SnapTemplate.Slot slot = window.snap.slot;
            if (!slotFits(slot)) {
                // A slot that cannot stay readable falls back to the full work area.
                projectFull(window);
                return;
            }
            float halfGap = gap() / 2;
            float left = margin + slot.x0 * areaW + (slot.x0 > 0 ? halfGap : 0);
            float right = margin + slot.x1 * areaW - (slot.x1 < 1 ? halfGap : 0);
            float top = margin + slot.y0 * areaH + (slot.y0 > 0 ? halfGap : 0);
            float bottom = margin + slot.y1 * areaH - (slot.y1 < 1 ? halfGap : 0);
            setSnappedBounds(window, left, top, right - left, bottom - top);
        }
    }

    private void projectFull(Window window) {
        // Maximized PC windows flush directly against screen top/left/right and the taskbar.
        window.left = 0;
        window.top = title;
        window.width = Math.max(1, sceneW);
        window.height = Math.max(1, workH - title);
    }

    /** Snapped slots bypass the free-window caption-button clamp so narrow thirds/quadrants stay aligned. */
    private void setSnappedBounds(Window window, float left, float top, float width, float height) {
        window.left = Math.round(left);
        window.top = Math.round(top) + title;
        window.width = Math.round(width);
        window.height = Math.round(height) - title;
    }

    private void projectFree(Window window) {
        float left = margin + areaW * window.x, top = margin + areaH * window.y;
        float width = areaW * window.w, height = areaH * window.h;
        if (window.aspect > 0) {
            fitAspect(window, left, top, width, Math.max(1, height - title));
            if (window.x >= 0) window.left = Math.max(margin, window.left);
        } else position(window, left, top, width, height);
        // A smaller viewport can grow a normal window to its minimum size.
        // Only preserve overflow on axes where the user actually placed it outside.
        if (window.x + window.w <= 1.0001f)
            window.left = Math.min(window.left, margin + areaW - window.width);
        if (window.y + window.h <= 1.0001f)
            window.top = Math.min(window.top, margin + areaH - window.height);
    }

    void toggleLock(Window window) {
        window.locked = !window.locked;
        if (window.locked && window.aspect == 0) window.aspect = freeAspect(window);
    }

    private float freeAspect(Window window) {
        if (window.snap == Snap.NONE) return window.width / window.height;
        return limit(Math.round(window.w * areaW), minWidth(window), areaW)
                / (limit(Math.round(window.h * areaH), minHeight(window), areaH) - title);
    }

    void setAspect(Window window, float aspect) {
        if (!(aspect > 0) || !Float.isFinite(aspect)) return;
        if (window.snap == Snap.NONE && window.aspect == aspect) return;
        cancel();
        window.previous = new Placement(window);
        if (window.snap != Snap.NONE) {
            window.snap = Snap.NONE;
            project(window);
        }
        window.aspect = aspect;
        window.minWidthDp = MIN_WIDTH_DP;
        window.minHeightDp = MIN_CONTENT_HEIGHT_DP;
        fitAspect(window, window.left, window.top - title, window.width, window.height);
        window.left = limit(window.left, margin, margin + areaW - window.width);
        window.top = Math.min(window.top, margin + areaH - window.height);
        remember(window);
    }

    void restoreSize(Window window) {
        Placement previous = window.previous;
        if (previous == null) return;
        cancel();
        window.previous = null;
        window.x = previous.x;
        window.y = previous.y;
        window.w = previous.w;
        window.h = previous.h;
        window.aspect = previous.aspect;
        window.minWidthDp = previous.minWidthDp;
        window.minHeightDp = previous.minHeightDp;
        window.snap = Snap.NONE;
        project(window);
        if (window.locked && window.aspect == 0) window.aspect = freeAspect(window);
    }

    // Keep the content center and area when possible. On a short landscape screen a
    // portrait preset can require less than the usual minimum width to fit at all.
    private void fitAspect(Window window, float left, float top, float width, float contentHeight) {
        float r = window.aspect;
        float max = Math.min(areaH - title, areaW / r);
        float min = Math.min(max, Math.max(minHeight(window) - title, minWidth(window) / r));
        float h = limit((float) Math.sqrt(width * contentHeight / r), min, max);
        float w = Math.max(1, Math.round(h * r));
        h = Math.max(1, Math.round(h));
        setBounds(window, left + (width - w) / 2, top + (contentHeight - h) / 2, w, h + title);
    }

    private void position(Window window, float left, float top, float width, float height) {
        width = limit(Math.round(width), minWidth(window), areaW);
        height = limit(Math.round(height), minHeight(window), areaH);
        setBounds(window, left, top, width, height);
    }

    private void setBounds(Window window, float left, float top, float width, float height) {
        // Leave a draggable title segment beyond the three 40dp caption buttons on the right.
        float leftLimit = margin + Math.min(width, 168 * dp) - width;
        float rightLimit = margin + areaW - Math.min(width, 56 * dp);
        window.left = limit(Math.round(left), leftLimit, rightLimit);
        window.top = limit(Math.round(top), margin, margin + areaH - title) + title;
        window.width = width;
        window.height = height - title;
    }

    private void remember(Window window) {
        // A preset may have fitted below the usual minimum. Keep that legal size
        // for projection, cancellation and locking until the user grows the window.
        window.minWidthDp = Math.min(MIN_WIDTH_DP, window.width / dp);
        window.minHeightDp = Math.min(MIN_CONTENT_HEIGHT_DP, window.height / dp);
        window.x = (window.left - margin) / areaW;
        window.y = (window.top - title - margin) / areaH;
        window.w = window.width / areaW;
        window.h = (window.height + title) / areaH;
        window.snap = Snap.NONE;
    }

    void place(Window window, float x, float y) {
        cancel();
        raise(window);
        window.snap = Snap.NONE;
        project(window);
        setBounds(window, x - window.width / 2, y - title / 2, window.width, window.height + title);
        remember(window);
    }

    /** Keep minimized tasks in the bar. Refuse an unreadable grid instead of losing controls. */
    boolean arrange(boolean tile) {
        cancel();
        int count = 0;
        for (Window window : stack) if (!window.minimized) count++;
        if (count == 0) return false;
        int cols = 1, rows = 1;
        if (tile) {
            int maxCols = (int) ((areaW + gap()) / (minWidth() + gap()));
            int maxRows = (int) ((areaH + gap()) / (minHeight() + gap()));
            int minCols = (count + maxRows - 1) / maxRows;
            if (minCols > maxCols) return false;
            int preferred = Math.round((float) Math.sqrt(count * areaW / areaH));
            cols = Math.min(count, Math.max(minCols, Math.min(preferred, maxCols)));
            rows = (count + cols - 1) / cols;
        }
        int i = 0;
        for (Window window : windows.values()) {
            if (window.minimized) continue;
            window.aspect = 0;
            window.locked = false;
            window.previous = null;
            if (tile) {
                int row = i / cols;
                int inRow = Math.min(cols, count - row * cols);
                float cellW = (areaW + gap()) / inRow, cellH = (areaH + gap()) / rows;
                position(window, margin + (i % cols) * cellW, margin + row * cellH,
                        cellW - gap(), cellH - gap());
                remember(window);
            } else cascade(window, i);
            i++;
        }
        return true;
    }

    float previewLeft() {
        if (preview == Snap.FULL) return 0;
        SnapTemplate.Slot slot = preview.slot;
        return slot == null ? margin : margin + slot.x0 * areaW + (slot.x0 > 0 ? gap() / 2 : 0);
    }
    float previewRight() {
        if (preview == Snap.FULL) return sceneW;
        SnapTemplate.Slot slot = preview.slot;
        return slot == null ? margin + areaW
                : margin + slot.x1 * areaW - (slot.x1 < 1 ? gap() / 2 : 0);
    }
    float previewTop() {
        if (preview == Snap.FULL) return 0;
        SnapTemplate.Slot slot = preview.slot;
        return slot == null ? margin : margin + slot.y0 * areaH + (slot.y0 > 0 ? gap() / 2 : 0);
    }
    float previewBottom() {
        if (preview == Snap.FULL) return workH;
        SnapTemplate.Slot slot = preview.slot;
        return slot == null ? margin + areaH
                : margin + slot.y1 * areaH - (slot.y1 < 1 ? gap() / 2 : 0);
    }

    void begin(Window window, boolean resize, float x, float y) {
        begin(window, resize ? (EDGE_RIGHT | EDGE_BOTTOM) : EDGE_NONE, x, y);
    }

    void begin(Window window, int edges, float x, float y) {
        cancel();
        raise(window);
        held = window;
        resizeEdges = edges;
        unsnapping = edges == EDGE_NONE && window.snap != Snap.NONE;
        downX = x;
        downY = y;
        initialX = window.left;
        initialY = window.top - title;
        initialW = window.width;
        initialH = window.height + title;
        if (edges == EDGE_NONE && window.snap != Snap.NONE) {
            projectFree(window);
            initialX = x - (x - initialX) * window.width / initialW;
            initialW = window.width;
            initialH = window.height + title;
        }
    }

    // Preview never changes the committed placement. No snapshot or allocation per MOVE.
    void drag(float x, float y) {
        if (held == null) return;
        float dx = x - downX, dy = y - downY;
        if (resizeEdges != EDGE_NONE && held.locked) {
            dragLocked(dx, dy);
        } else if (resizeEdges != EDGE_NONE) {
            // A portrait preset can already be narrower than the usual minimum.
            float minW = Math.min(initialW, minWidth()), minH = Math.min(initialH, minHeight());
            float newLeft = initialX;
            float newTop = initialY;
            float newWidth = initialW;
            float newHeight = initialH;
            if ((resizeEdges & EDGE_LEFT) != 0) {
                float rightEdge = initialX + initialW;
                newLeft = limit(initialX + dx, Math.max(Math.min(margin, initialX), rightEdge - areaW), rightEdge - minW);
                newWidth = rightEdge - newLeft;
            } else if ((resizeEdges & EDGE_RIGHT) != 0) {
                newWidth = Math.min(initialW + dx, Math.max(initialW, margin + areaW - initialX));
            }
            if ((resizeEdges & EDGE_TOP) != 0) {
                float bottomEdge = initialY + initialH;
                newTop = limit(initialY + dy, Math.max(margin, bottomEdge - areaH), bottomEdge - minH);
                newHeight = bottomEdge - newTop;
            } else if ((resizeEdges & EDGE_BOTTOM) != 0) {
                newHeight = Math.min(initialH + dy, Math.max(initialH, margin + areaH - initialY));
            }
            setBounds(held, newLeft, newTop, limit(Math.round(newWidth), minW, areaW),
                    limit(Math.round(newHeight), minH, areaH));
        } else {
            setBounds(held, initialX + dx, initialY + dy, initialW, initialH);
            float edge = 24 * dp;
            float cornerH = workH * .15f;
            // Edge zones preserve existing top->FULL and side->HALF behavior in their main
            // bands, while reserving top outer sixths for thirds and side end bands for
            // quadrants. Every target rectangle comes from SnapTemplate; no allocation.
            if (y < edge) {
                // Use the window's own geometry, not the finger's grab offset on the title
                // bar. Otherwise the same mirrored window position activates on one side
                // only, depending on where the user happened to grab the title bar.
                if (pickerEnabled && DesktopSnapTrigger.reservesTopCenter(
                        held.left, held.width, held.top - title, sceneW, edge)) {
                    preview = Snap.NONE;
                } else if (edgeSnapEnabled && x < sceneW / 6f) preview = pick(Snap.THIRD_LEFT);
                else if (edgeSnapEnabled && x > sceneW * 5f / 6f) preview = pick(Snap.THIRD_RIGHT);
                // If the picker is off, this band keeps the original maximize-on-drag-to-top behaviour.
                else preview = pickerEnabled ? Snap.NONE : Snap.FULL;
            } else if (x < edge) {
                if (edgeSnapEnabled && y < cornerH) preview = pick(Snap.QUAD_TL);
                else if (edgeSnapEnabled && y > workH - cornerH) preview = pick(Snap.QUAD_BL);
                else preview = pick(Snap.LEFT);
            } else if (x > sceneW - edge) {
                if (edgeSnapEnabled && y < cornerH) preview = pick(Snap.QUAD_TR);
                else if (edgeSnapEnabled && y > workH - cornerH) preview = pick(Snap.QUAD_BR);
                else preview = pick(Snap.RIGHT);
            } else {
                preview = Snap.NONE;
            }
        }
    }

    private Snap pick(Snap candidate) {
        return slotFits(candidate.slot) ? candidate : Snap.NONE;
    }

    // Project the pointer delta onto the aspect diagonal. The opposite corner
    // stays fixed; a single edge grows around the midpoint on the other axis.
    private void dragLocked(float dx, float dy) {
        float r = held.aspect;
        boolean left = (resizeEdges & EDGE_LEFT) != 0, top = (resizeEdges & EDGE_TOP) != 0;
        boolean horizontal = (resizeEdges & (EDGE_LEFT | EDGE_RIGHT)) != 0;
        boolean vertical = (resizeEdges & (EDGE_TOP | EDGE_BOTTOM)) != 0;
        float dw = left ? -dx : dx, dh = top ? -dy : dy;
        float delta = !vertical ? dw / r : !horizontal ? dh : (dw * r + dh) / (1 + r * r);
        float maxW = areaW, maxH = areaH;
        if (horizontal) maxW = Math.min(areaW, initialW + Math.max(0,
                left ? initialX - margin : margin + areaW - initialX - initialW));
        if (vertical) maxH = Math.min(areaH, initialH + Math.max(0,
                top ? initialY - margin : margin + areaH - initialY - initialH));
        float max = Math.min(maxH - title, maxW / r);
        float min = Math.min(max, Math.max(minHeight(held) - title, minWidth(held) / r));
        float h = limit(initialH - title + delta, min, max);
        float w = Math.round(h * r);
        h = Math.round(h) + title;
        float x = initialX + (initialW - w) * (horizontal ? (left ? 1 : 0) : .5f);
        float y = initialY + (initialH - h) * (vertical ? (top ? 1 : 0) : .5f);
        if (!horizontal && initialX >= margin && initialX + initialW <= margin + areaW)
            x = limit(x, margin, margin + areaW - w);
        if (!vertical && initialY + initialH <= margin + areaH)
            y = limit(y, margin, margin + areaH - h);
        setBounds(held, x, y, w, h);
    }

    void commit(float x, float y) {
        if (held == null) return;
        drag(x, y);
        if (resizeEdges != EDGE_NONE && !held.locked
                && (held.width != initialW || held.height + title != initialH)) held.aspect = 0;
        if (preview == Snap.NONE) remember(held);
        else {
            if (preview == Snap.FULL && !held.maximized()) held.beforeMax = held.snap;
            held.snap = preview;
            project(held);
        }
        held = null;
        resizeEdges = EDGE_NONE;
        unsnapping = false;
        preview = Snap.NONE;
    }

    Window cancel() {
        Window restored = held;
        if (restored != null) project(restored);
        held = null;
        resizeEdges = EDGE_NONE;
        unsnapping = false;
        preview = Snap.NONE;
        return restored;
    }
}
