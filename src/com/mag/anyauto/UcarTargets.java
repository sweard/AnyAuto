package com.mag.anyauto;

import java.util.ArrayList;
import java.util.List;

/** Geometry for one Amap scan. No accessibility nodes, IDs or labels are retained. */
final class UcarTargets {
    private FocusTarget home, company, search, cruise, routeList, routeBack, routeStart;
    private FocusTarget exit, cancel, close, zoom, history, shortcuts;
    private final List<FocusTarget> empty = new ArrayList<>();
    private final List<FocusTarget> routeRows = new ArrayList<>();
    private boolean recognized;

    void record(String id, FocusTarget b, boolean actionable, boolean blank, boolean row) {
        if (row && actionable) routeRows.add(b);
        if (blank && actionable && id.isEmpty()) empty.add(b);
        switch (id) {
            case "hc_home_search": search = b; break;
            case "hc_go_home": if (actionable) home = b; break;
            case "hc_go_company": if (actionable) company = b; break;
            case "hc_cruise": cruise = b; break;
            case "hc_result_search_list": routeList = b; break;
            case "hc_result_back_btn": routeBack = b; break;
            case "hc_result_navi_btn": routeStart = b; break;
            case "hc_common_scale_large_btn": zoom = b; break;
            case "hc_search_history_list": history = b; break;
            case "hc_search_go_home_btn": shortcuts = b; break;
            case "hc_navi_exit_navi_btn": if (actionable) close = b; break;
            case "hc_navi_exit_navi_bar_positive": exit = b; break;
            case "car_projection_exit_navi_cancel": cancel = b; break;
            default: return;
        }
        recognized = true;
    }

    private static boolean encloses(FocusTarget p, FocusTarget c) {
        return p.left <= c.left && p.top <= c.top && p.right >= c.right && p.bottom >= c.bottom;
    }

    // Only replace a surviving tap target when both real labels cover the same action bar.
    private boolean splitExit(List<FocusTarget> boxes) {
        if (exit == null || cancel == null || exit.editor || cancel.editor || exit.right > cancel.left
                || Math.abs(exit.y() - cancel.y()) > (exit.bottom - exit.top) / 4) return false;
        for (int i = 0; i < boxes.size(); i++) {
            FocusTarget bar = boxes.get(i);
            if (bar.editor || !encloses(bar, exit) || !encloses(bar, cancel)) continue;
            int minHeight = (bar.bottom - bar.top) * 3 / 4;
            int minWidth = (bar.right - bar.left) / 3;
            if (exit.bottom - exit.top < minHeight || cancel.bottom - cancel.top < minHeight
                    || exit.right - exit.left < minWidth || cancel.right - cancel.left < minWidth)
                continue;
            for (FocusTarget other : boxes) {
                if (other != bar && (other.contains(exit.x(), exit.y())
                        || other.contains(cancel.x(), cancel.y()))) return false;
            }
            boxes.set(i, exit);
            boxes.add(i + 1, cancel);
            return true;
        }
        return false;
    }

    // A single caption or icon may represent the entire shortcut. Preserve independent actions.
    private static void promote(List<FocusTarget> boxes, FocusTarget action) {
        if (action == null || action.editor) return;
        int index = -1;
        for (int i = 0; i < boxes.size(); i++) {
            FocusTarget t = boxes.get(i);
            if (encloses(action, t)) {
                if (index >= 0 || t.editor) return;
                index = i;
            } else if (t.contains(action.x(), action.y())) return;
        }
        if (index >= 0) boxes.set(index, action);
    }

    private void mergeRoutes(List<FocusTarget> boxes) {
        if (routeList == null || routeStart == null) return;
        int width = routeList.right - routeList.left;
        rows: for (FocusTarget row : routeRows) {
            if (row.editor || !encloses(routeList, row) || row.right - row.left < width * 4 / 5
                    || row.bottom - row.top > width / 2) continue;
            // Duration and distance are two stacked, aligned labels for one route.
            int first = -1, second = -1;
            for (int i = 0; i < boxes.size(); i++) {
                FocusTarget t = boxes.get(i);
                if (encloses(row, t)) {
                    if (first < 0) first = i;
                    else if (second < 0) second = i;
                    else continue rows;
                } else if (t.contains(row.x(), row.y())) continue rows;
            }
            if (second < 0) continue;
            FocusTarget a = boxes.get(first), b = boxes.get(second);
            if (a.editor || b.editor || (a.bottom > b.top && b.bottom > a.top)
                    || Math.abs(a.left - b.left) > 3 || Math.abs(a.right - b.right) > 3
                    || a.right - a.left < (row.right - row.left) * 3 / 4) continue;
            boxes.set(first, row);
            boxes.remove(second);
        }
        if (routeBack != null && boxes.stream().anyMatch(routeBack::sameBox)) {
            boxes.removeIf(t -> !t.editor && !t.sameBox(routeBack) && encloses(t, routeBack)
                    && t.bottom <= routeList.top && t.right - t.left >= width);
        }
    }

    int normalize(List<FocusTarget> boxes, int width) {
        if (!recognized) return StepOrder.SPATIAL;
        if (splitExit(boxes)) return 0;
        promote(boxes, close);
        promote(boxes, home);
        promote(boxes, company);
        // Only the blank filler immediately above Cruise. Unlabelled map icons are useful.
        if (search != null && cruise != null) {
            boxes.removeIf(t -> !t.editor && empty.stream().anyMatch(t::sameBox)
                    && Math.abs(t.left - cruise.left) <= 2 && Math.abs(t.bottom - cruise.top) <= 2
                    && t.right <= cruise.right && t.top > search.bottom);
        }
        mergeRoutes(boxes);
        if (history != null && shortcuts != null && history.right < shortcuts.left)
            return (history.right + shortcuts.left) / 2;
        FocusTarget panel = routeStart != null ? routeStart : search;
        if (panel != null && zoom != null && panel.right < zoom.left && panel.right < width * 2 / 3)
            return (panel.right + zoom.left) / 2;
        return 0;
    }
}
