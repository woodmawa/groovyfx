/*
 * SPDX-License-Identifier: Apache-2.0
 */
package groovyx.javafx.diagram

import groovy.transform.CompileStatic
import groovy.transform.PackageScope
import javafx.geometry.Bounds
import javafx.geometry.Point2D

/** Works out where connector lines run. */
@CompileStatic
@PackageScope
class Lines {

    private static final double LOOP = 30

    static double distanceToSegment(Point2D p, Point2D a, Point2D b) { p.distance(nearest(p, a, b)) }

    private static Point2D nearest(Point2D p, Point2D a, Point2D b) {
        Point2D d = b.subtract(a)
        double length2 = d.dotProduct(d)
        if (length2 == 0) return a
        a.add(d.multiply(Math.max(0d, Math.min(1d, p.subtract(a).dotProduct(d) / length2))))
    }

    static double distance(Point2D p, List<Point2D> line) {
        double best = Double.MAX_VALUE
        for (int i = 1; i < line.size(); i++) best = Math.min(best, distanceToSegment(p, line[i - 1], line[i]))
        best
    }

    static double length(List<Point2D> line) {
        double sum = 0
        for (int i = 1; i < line.size(); i++) sum += line[i].distance(line[i - 1])
        sum
    }

    /** How far along the line the point nearest to {@code p} is. */
    static double positionOf(Point2D p, List<Point2D> line) {
        double best = Double.MAX_VALUE, walked = 0, answer = 0
        for (int i = 1; i < line.size(); i++) {
            Point2D near = nearest(p, line[i - 1], line[i])
            if (near.distance(p) < best) {
                best = near.distance(p)
                answer = walked + near.distance(line[i - 1])
            }
            walked += line[i].distance(line[i - 1])
        }
        answer
    }

    /** The point this far along, from 0 to 1, and the direction of the line there. */
    static List<Point2D> pointAndDirection(List<Point2D> line, double fraction) {
        double left = length(line) * fraction
        for (int i = 1; i < line.size(); i++) {
            double step = line[i].distance(line[i - 1])
            if (step > 0 && (left <= step || i == line.size() - 1)) {
                Point2D direction = line[i].subtract(line[i - 1]).normalize()
                return [line[i - 1].add(direction.multiply(Math.min(left, step))), direction]
            }
            left -= step
        }
        [line[0], new Point2D(1, 0)]
    }

    static List<Point2D> route(DiagramConnector c) {
        DiagramShape s = c.source, t = c.target
        List<Point2D> bends = c.bends
        boolean freeStart = c.sourceAnchor == null, freeEnd = c.targetAnchor == null
        if (s.is(t) && bends.isEmpty() && freeStart && freeEnd) return loop(s)

        Point2D a = freeStart ? s.centre : s.pointAt(c.sourceAnchor)
        Point2D b = freeEnd ? t.centre : t.pointAt(c.targetAnchor)
        List<Point2D> line
        if (c.routing == DiagramConnector.Routing.ORTHOGONAL) {
            line = rightAngles(c, a, b)
        } else {
            if (bends.isEmpty() && freeStart && freeEnd) a = level(s.box, a, b)
            line = ([a] + bends + [b]) as List<Point2D>
        }
        if (freeStart) line = trimStart(line, s)
        if (freeEnd) line = trimStart(line.reverse(), t).reverse()
        line
    }

    /** Two shapes that are nearly in line get a level connector rather than a slightly sloping one. */
    private static Point2D level(Bounds from, Point2D a, Point2D b) {
        double within = 10
        double dx = Math.abs(a.x - b.x), dy = Math.abs(a.y - b.y)
        if (dy <= within && dx > dy && b.y > from.minY && b.y < from.maxY) return new Point2D(a.x, b.y)
        if (dx <= within && dy > dx && b.x > from.minX && b.x < from.maxX) return new Point2D(b.x, a.y)
        a
    }

    /** Cut off the part of the line that runs inside the shape it starts from. */
    private static List<Point2D> trimStart(List<Point2D> line, DiagramShape shape) {
        int last = -1
        for (int i = 0; i < line.size() - 1; i++) if (shape.covers(line[i].x, line[i].y, 0)) last = i
        if (last < 0 || shape.covers(line[last + 1].x, line[last + 1].y, 0)) return line
        Point2D inside = line[last], outside = line[last + 1]
        while (inside.distance(outside) > 0.01d) {
            Point2D middle = inside.midpoint(outside)
            if (shape.covers(middle.x, middle.y, 0)) inside = middle else outside = middle
        }
        [outside] + line.subList(last + 1, line.size())
    }

    private static List<Point2D> loop(DiagramShape s) {
        Point2D top = s.pointAt(new Point2D(1, 0.25d)), bottom = s.pointAt(new Point2D(1, 0.75d))
        [top, top.add(LOOP, 0), bottom.add(LOOP, 0), bottom]
    }

    private static List<Point2D> rightAngles(DiagramConnector c, Point2D a, Point2D b) {
        Bounds s = c.source.box, t = c.target.box
        double acrossGap = Math.max(t.minX - s.maxX, s.minX - t.maxX)
        double downGap = Math.max(t.minY - s.maxY, s.minY - t.maxY)
        boolean level = acrossGap >= downGap
        boolean free = c.sourceAnchor == null && c.targetAnchor == null && c.bends.isEmpty()

        Double turn = null   // where a Z shaped line crosses over: the middle of the gap between the shapes
        if (c.bends.isEmpty()) {
            if (level && acrossGap > 0) turn = (Math.max(s.minX, t.minX) + Math.min(s.maxX, t.maxX)) / 2
            if (!level && downGap > 0) turn = (Math.max(s.minY, t.minY) + Math.min(s.maxY, t.maxY)) / 2
        }
        if (free && level) {   // one straight line where the shapes are far enough alongside each other
            double from = Math.max(s.minY, t.minY), to = Math.min(s.maxY, t.maxY)
            if (to - from >= 10) { a = new Point2D(a.x, (from + to) / 2); b = new Point2D(b.x, a.y) }
        } else if (free) {
            double from = Math.max(s.minX, t.minX), to = Math.min(s.maxX, t.maxX)
            if (to - from >= 10) { a = new Point2D((from + to) / 2, a.y); b = new Point2D(a.x, b.y) }
        }

        boolean startLevel = sideways(c.sourceAnchor, level), endLevel = sideways(c.targetAnchor, level)
        List<Point2D> stops = ([a] + c.bends + [b]) as List<Point2D>
        List<Point2D> line = [a]
        boolean heading = startLevel
        for (int i = 1; i < stops.size(); i++) {
            Point2D from = stops[i - 1], to = stops[i]
            double dx = Math.abs(from.x - to.x), dy = Math.abs(from.y - to.y)
            boolean arriving = i == stops.size() - 1 ? endLevel : !heading
            if (dx < 0.5d || dy < 0.5d) {
                arriving = dx > dy
            } else if (heading != arriving) {
                line.add(heading ? new Point2D(to.x, from.y) : new Point2D(from.x, to.y))
            } else if (heading) {
                double x = turn != null && level ? turn : (from.x + to.x) / 2
                line.add(new Point2D(x, from.y)); line.add(new Point2D(x, to.y))
            } else {
                double y = turn != null && !level ? turn : (from.y + to.y) / 2
                line.add(new Point2D(from.x, y)); line.add(new Point2D(to.x, y))
            }
            line.add(to)
            heading = arriving
        }
        line
    }

    private static boolean sideways(Point2D anchor, boolean otherwise) {
        if (anchor == null) return otherwise
        if (anchor.x <= 0 || anchor.x >= 1) return true
        if (anchor.y <= 0 || anchor.y >= 1) return false
        otherwise
    }
}
