package app.spoilershield;

import android.graphics.Rect;
import android.view.accessibility.AccessibilityNodeInfo;

import java.util.ArrayList;
import java.util.List;

/** Walks one window's content and returns the areas to cover. */
final class ScreenScanner {
    private static final int MAX_NODES = 4000;
    private static final int MAX_DEPTH = 120;
    /** Outside a list, a cover never grows past this share of the screen height. */
    private static final float MAX_BLOCK = 0.45f;
    /** List items shorter than this may be one slice of a post, so their neighbours are covered too. */
    private static final float SLICE = 0.35f;

    private static final class Step {
        final AccessibilityNodeInfo node;
        final Rect bounds = new Rect();
        final int index;
        final int childCount;
        final boolean web, scrollable, list;

        Step(AccessibilityNodeInfo node, int index) {
            this.node = node;
            this.index = index;
            node.getBoundsInScreen(bounds);
            childCount = node.getChildCount();
            CharSequence type = node.getClassName();
            web = type != null && type.toString().endsWith("WebView");
            scrollable = node.isScrollable();
            list = !web && childCount > 1 && (scrollable || node.getCollectionInfo() != null);
        }
    }

    private final WordMatcher matcher;
    private final int screenHeight;
    private final boolean coverNeighbours;
    private final boolean tight;
    private final List<Step> path = new ArrayList<>();
    private final List<Rect> covers = new ArrayList<>();
    private int visited;

    /** @param tight cover only the matching text itself (used on this app's own screen) */
    ScreenScanner(WordMatcher matcher, int screenHeight, boolean coverNeighbours, boolean tight) {
        this.matcher = matcher;
        this.screenHeight = screenHeight;
        this.coverNeighbours = coverNeighbours;
        this.tight = tight;
    }

    List<Rect> scan(AccessibilityNodeInfo root) {
        visit(root, 0);
        return covers;
    }

    private void visit(AccessibilityNodeInfo node, int index) {
        if (node == null || visited++ > MAX_NODES || path.size() > MAX_DEPTH) return;
        if (!node.isVisibleToUser() || node.isPassword()) return;

        Step step = new Step(node, index);
        if (step.bounds.isEmpty() && step.childCount == 0) return;
        if (!step.bounds.isEmpty() && alreadyCovered(step.bounds)) return;

        path.add(step);
        // Text boxes are skipped so you can still type; web views carry the page title as their text.
        boolean readable = !node.isEditable() && !step.web && !step.scrollable && !step.bounds.isEmpty();
        if (readable && (matcher.matches(node.getText()) || matcher.matches(node.getContentDescription()))) {
            covers.add(areaToCover());
        } else if (!node.isEditable()) {
            for (int i = 0; i < step.childCount; i++) visit(node.getChild(i), i);
        }
        path.remove(path.size() - 1);
    }

    private boolean alreadyCovered(Rect r) {
        for (Rect c : covers) if (c.contains(r)) return true;
        return false;
    }

    /** Grows from the matching text to the post, card or result that holds it. */
    private Rect areaToCover() {
        int last = path.size() - 1;
        Rect area = new Rect(path.get(last).bounds);
        if (tight) return area;
        for (int i = last; i > 0; i--) {
            Step parent = path.get(i - 1);
            if (parent.list) return listItem(path.get(i), parent, area);
            if (parent.scrollable || parent.web) break;
            if (parent.bounds.height() <= screenHeight * MAX_BLOCK) area.union(parent.bounds);
        }
        return area;
    }

    private Rect listItem(Step item, Step list, Rect fallback) {
        Rect area = new Rect(item.bounds);
        if (area.isEmpty()) area.set(fallback);
        if (coverNeighbours && area.height() < screenHeight * SLICE) {
            Rect own = new Rect(area);
            addNeighbour(area, own, list, item.index - 1);
            addNeighbour(area, own, list, item.index + 1);
        }
        if (!list.bounds.isEmpty() && !area.intersect(list.bounds)) return fallback;
        return area;
    }

    private void addNeighbour(Rect area, Rect own, Step list, int index) {
        if (index < 0 || index >= list.childCount) return;
        AccessibilityNodeInfo node = list.node.getChild(index);
        if (node == null || !node.isVisibleToUser()) return;
        Rect r = new Rect();
        node.getBoundsInScreen(r);
        boolean sameColumn = r.left < own.right && own.left < r.right;
        boolean stacked = r.top >= own.bottom || r.bottom <= own.top;
        if (!r.isEmpty() && sameColumn && stacked) area.union(r);
    }
}
