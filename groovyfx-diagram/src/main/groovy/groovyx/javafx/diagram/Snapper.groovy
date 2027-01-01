/*
 * SPDX-License-Identifier: Apache-2.0
 */
package groovyx.javafx.diagram

import groovy.transform.CompileStatic
import groovy.transform.PackageScope
import javafx.geometry.BoundingBox
import javafx.geometry.Bounds

/** Finds the small nudge that lines a moving box up with the boxes around it. */
@CompileStatic
@PackageScope
class Snapper {

    /** One direction of the answer. {@code at} is where the edges meet; null when nothing is near. */
    static class Nudge {
        double by
        Double at
        Bounds other
    }

    final List<Bounds> others
    final double reach

    Snapper(List<Bounds> others, double reach) {
        this.others = others
        this.reach = reach
    }

    /** Edges meet edges, and centres meet centres. */
    Nudge across(Bounds box) {
        nearest([box.minX, box.maxX], box.centerX) { Bounds b -> [b.minX, b.maxX, b.centerX] }
    }

    Nudge down(Bounds box) {
        nearest([box.minY, box.maxY], box.centerY) { Bounds b -> [b.minY, b.maxY, b.centerY] }
    }

    /** For resizing, where a single edge moves. */
    Nudge edgeAcross(double x) { nearest([x], null) { Bounds b -> [b.minX, b.maxX, b.centerX] } }
    Nudge edgeDown(double y) { nearest([y], null) { Bounds b -> [b.minY, b.maxY, b.centerY] } }

    private Nudge nearest(List<Double> edges, Double centre, Closure<List<Double>> linesOf) {
        Nudge best = new Nudge()
        double distance = reach
        for (Bounds b : others) {
            List<Double> lines = linesOf.call(b)
            for (int i = 0; i < 3; i++) {
                for (Double mine : (i < 2 ? edges : [centre])) {
                    if (mine == null) continue
                    double by = lines[i] - mine
                    if (Math.abs(by) < distance || (best.at == null && Math.abs(by) <= distance)) {
                        distance = Math.abs(by)
                        best = new Nudge(by: by, at: lines[i], other: b)
                    }
                }
            }
        }
        best
    }

    static Bounds union(Collection<Bounds> boxes) {
        if (boxes.isEmpty()) return null
        double x1 = Double.MAX_VALUE, y1 = Double.MAX_VALUE, x2 = -Double.MAX_VALUE, y2 = -Double.MAX_VALUE
        for (Bounds b : boxes) {
            x1 = Math.min(x1, b.minX); y1 = Math.min(y1, b.minY)
            x2 = Math.max(x2, b.maxX); y2 = Math.max(y2, b.maxY)
        }
        new BoundingBox(x1, y1, x2 - x1, y2 - y1)
    }
}
