package istu.quartz.model;

import java.awt.Point;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.awt.geom.Path2D;
import java.util.LinkedHashMap;
import java.util.Map;

public final class GrainConvexHull {

    private GrainConvexHull() {
    }

    public static List<Point> build(GrainLabelMap labels, int grainId) {
        if (labels == null) {
            throw new IllegalArgumentException("Карта зерен не задана.");
        }
        if (grainId <= 0) {
            return Collections.emptyList();
        }

        int width = labels.getWidth();
        int height = labels.getHeight();
        List<Point> boundary = new ArrayList<>();

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                if (labels.labelAt(x, y) != grainId) {
                    continue;
                }

                if (labels.labelAt(x - 1, y) != grainId
                        || labels.labelAt(x + 1, y) != grainId
                        || labels.labelAt(x, y - 1) != grainId
                        || labels.labelAt(x, y + 1) != grainId) {
                    boundary.add(new Point(x, y));
                }
            }
        }

        return monotoneChain(boundary);
    }

    private static List<Point> monotoneChain(List<Point> points) {
        if (points.size() <= 1) {
            return points;
        }

        points.sort((a, b) -> {
            int byX = Integer.compare(a.x, b.x);
            return byX != 0 ? byX : Integer.compare(a.y, b.y);
        });

        List<Point> lower = new ArrayList<>();
        for (Point point : points) {
            while (lower.size() >= 2 && cross(lower.get(lower.size() - 2),
                    lower.get(lower.size() - 1), point) <= 0) {
                lower.remove(lower.size() - 1);
            }
            lower.add(point);
        }

        List<Point> upper = new ArrayList<>();
        for (int i = points.size() - 1; i >= 0; i--) {
            Point point = points.get(i);
            while (upper.size() >= 2 && cross(upper.get(upper.size() - 2),
                    upper.get(upper.size() - 1), point) <= 0) {
                upper.remove(upper.size() - 1);
            }
            upper.add(point);
        }

        lower.remove(lower.size() - 1);
        upper.remove(upper.size() - 1);
        lower.addAll(upper);
        return lower;
    }

    public static double perimeter(List<Point> hull) {
        if (hull == null || hull.size() < 2) {
            return 0.0;
        }

        double perimeter = 0.0;

        for (int i = 0; i < hull.size(); i++) {
            Point current = hull.get(i);
            Point next = hull.get((i + 1) % hull.size());

            perimeter += Math.hypot(
                    next.x - current.x,
                    next.y - current.y
            );
        }

        return perimeter;
    }

    public static List<Integer> bayAreas(GrainLabelMap labels, int grainId, List<Point> hull, int minArea) {
        List<Integer> areas = new ArrayList<>();
        if (labels == null || grainId <= 0 || hull == null || hull.size() < 3) {
            return areas;
        }

        Path2D.Double path = new Path2D.Double();
        int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE, maxY = Integer.MIN_VALUE;
        for (int i = 0; i < hull.size(); i++) {
            Point p = hull.get(i);
            if (i == 0) {
                path.moveTo(p.x + 0.5, p.y + 0.5);
            } else {
                path.lineTo(p.x + 0.5, p.y + 0.5);
            }
            minX = Math.min(minX, p.x);
            minY = Math.min(minY, p.y);
            maxX = Math.max(maxX, p.x);
            maxY = Math.max(maxY, p.y);
        }
        path.closePath();

        int w = maxX - minX + 1;
        int h = maxY - minY + 1;

        boolean[] open = new boolean[w * h];
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int ix = minX + x;
                int iy = minY + y;
                open[y * w + x] = path.contains(ix + 0.5, iy + 0.5)
                        && labels.labelAt(ix, iy) != grainId;
            }
        }

        int[] queue = new int[w * h];
        for (int start = 0; start < open.length; start++) {
            if (!open[start]) {
                continue;
            }
            int head = 0, tail = 0;
            queue[tail++] = start;
            open[start] = false;
            while (head < tail) {
                int index = queue[head++];
                int x = index % w;
                int y = index / w;
                if (x > 0 && open[index - 1]) { open[index - 1] = false; queue[tail++] = index - 1; }
                if (x < w - 1 && open[index + 1]) { open[index + 1] = false; queue[tail++] = index + 1; }
                if (y > 0 && open[index - w]) { open[index - w] = false; queue[tail++] = index - w; }
                if (y < h - 1 && open[index + w]) { open[index + w] = false; queue[tail++] = index + w; }
            }
            if (tail >= minArea) {
                areas.add(tail);
            }
        }
        return areas;
    }

    public static boolean[] bayMask(GrainLabelMap labels, int grainId, List<Point> hull, int minArea) {
        boolean[] result = new boolean[labels.getWidth() * labels.getHeight()];
        if (grainId <= 0 || hull == null || hull.size() < 3) {
            return result;
        }

        Path2D.Double path = new Path2D.Double();
        int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE, maxY = Integer.MIN_VALUE;
        for (int i = 0; i < hull.size(); i++) {
            Point p = hull.get(i);
            if (i == 0) {
                path.moveTo(p.x + 0.5, p.y + 0.5);
            } else {
                path.lineTo(p.x + 0.5, p.y + 0.5);
            }
            minX = Math.min(minX, p.x);
            minY = Math.min(minY, p.y);
            maxX = Math.max(maxX, p.x);
            maxY = Math.max(maxY, p.y);
        }
        path.closePath();

        int w = maxX - minX + 1;
        int h = maxY - minY + 1;
        boolean[] open = new boolean[w * h];
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int ix = minX + x;
                int iy = minY + y;
                open[y * w + x] = path.contains(ix + 0.5, iy + 0.5)
                        && labels.labelAt(ix, iy) != grainId;
            }
        }

        int[] queue = new int[w * h];
        for (int start = 0; start < open.length; start++) {
            if (!open[start]) {
                continue;
            }
            int head = 0, tail = 0;
            queue[tail++] = start;
            open[start] = false;
            while (head < tail) {
                int index = queue[head++];
                int x = index % w;
                int y = index / w;
                if (x > 0 && open[index - 1]) { open[index - 1] = false; queue[tail++] = index - 1; }
                if (x < w - 1 && open[index + 1]) { open[index + 1] = false; queue[tail++] = index + 1; }
                if (y > 0 && open[index - w]) { open[index - w] = false; queue[tail++] = index - w; }
                if (y < h - 1 && open[index + w]) { open[index + w] = false; queue[tail++] = index + w; }
            }
            if (tail >= minArea) {
                for (int i = 0; i < tail; i++) {
                    int index = queue[i];
                    result[(minY + index / w) * labels.getWidth() + (minX + index % w)] = true;
                }
            }
        }
        return result;
    }

    public static Map<Integer, List<Integer>> allBayAreas(GrainLabelMap labels) {
        Map<Integer, List<Point>> boundaries = new LinkedHashMap<>();
        for (int y = 0; y < labels.getHeight(); y++) {
            for (int x = 0; x < labels.getWidth(); x++) {
                int label = labels.labelAt(x, y);
                if (label == 0) {
                    continue;
                }
                if (labels.labelAt(x - 1, y) != label || labels.labelAt(x + 1, y) != label
                        || labels.labelAt(x, y - 1) != label || labels.labelAt(x, y + 1) != label) {
                    boundaries.computeIfAbsent(label, k -> new ArrayList<>()).add(new Point(x, y));
                }
            }
        }

        Map<Integer, List<Integer>> result = new LinkedHashMap<>();
        for (Map.Entry<Integer, List<Point>> entry : boundaries.entrySet()) {
            List<Point> hull = monotoneChain(entry.getValue());
            result.put(entry.getKey(), bayAreas(labels, entry.getKey(), hull, 1));
        }
        return result;
    }

    private static long cross(Point a, Point b, Point c) {
        return (long) (b.x - a.x) * (c.y - a.y)
                - (long) (b.y - a.y) * (c.x - a.x);
    }
}
