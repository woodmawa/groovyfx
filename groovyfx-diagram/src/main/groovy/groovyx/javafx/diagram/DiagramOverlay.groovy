/*
 * SPDX-License-Identifier: Apache-2.0
 */
package groovyx.javafx.diagram

import groovy.transform.CompileStatic
import groovy.transform.PackageScope
import javafx.geometry.BoundingBox
import javafx.geometry.Bounds
import javafx.geometry.Point2D
import javafx.scene.Group
import javafx.scene.shape.Circle
import javafx.scene.shape.Ellipse
import javafx.scene.shape.Line
import javafx.scene.shape.Polyline
import javafx.scene.shape.Rectangle
import javafx.scene.shape.Shape

/** Handles, guides and highlights. Drawn over the diagram at a constant size, whatever the zoom. */
@CompileStatic
@PackageScope
class DiagramOverlay extends Group {

    /** A square that resizes the selected shape: -1, 0 or 1 for which side it moves in each direction. */
    @groovy.transform.Canonical
    static class Handle { int across, down; Point2D at }

    private final DiagramSurface surface

    // All in diagram units
    Bounds rubberBand
    DiagramShape highlighted
    List<Point2D> preview
    List<Bounds> guides = []

    DiagramOverlay(DiagramSurface surface) {
        this.surface = surface
        setManaged(false)
        setMouseTransparent(true)
    }

    void clear() {
        rubberBand = null
        highlighted = null
        preview = null
        guides = []
    }

    /** The one shape that can be resized now, if there is one. */
    DiagramShape sizable() {
        DiagramElement only = surface.selection.size() == 1 ? surface.selection[0] : null
        only instanceof DiagramShape && ((DiagramShape) only).sizable ? (DiagramShape) only : null
    }

    List<Handle> handles() {
        DiagramShape shape = sizable()
        if (shape == null) return []
        Bounds b = shape.box
        double room = 20 / surface.zoom      // below this the corners are all that fits
        List<Handle> all = []
        for (int down = -1; down <= 1; down++) {
            for (int across = -1; across <= 1; across++) {
                if (across == 0 && (down == 0 || b.width < room) || down == 0 && b.height < room) continue
                all << new Handle(across, down, new Point2D(b.centerX + across * b.width / 2, b.centerY + down * b.height / 2))
            }
        }
        all
    }

    DiagramConnector onlyConnector() {
        DiagramElement only = surface.selection.size() == 1 ? surface.selection[0] : null
        only instanceof DiagramConnector ? (DiagramConnector) only : null
    }

    void refresh() {
        List<Shape> drawn = []
        surface.selection.each { if (it instanceof DiagramShape) drawn << box(((DiagramShape) it).box, 'diagram-selection') }
        handles().each { Handle h -> drawn << knob(h.at, 'diagram-handle', false) }
        DiagramConnector c = onlyConnector()
        if (c != null && c.points) {
            [c.points[0], c.points[-1]].each { Point2D p -> drawn << knob(p, 'diagram-handle', true) }
            c.bends.each { Point2D p -> drawn << knob(p, 'diagram-handle', false) }
        }
        if (highlighted != null) {
            Bounds b = highlighted.box
            drawn << (highlighted.outline == DiagramShape.Outline.ELLIPSE ? oval(b) : box(b, 'diagram-target'))
            if (preview != null) highlighted.attachmentPoints.each { Point2D p ->
                drawn << knob(highlighted.pointAt(p), 'diagram-attachment', true)
            }
        }
        if (preview != null) {
            Polyline line = new Polyline()
            preview.each { Point2D p -> Point2D v = surface.toView(p.x, p.y); line.points.addAll(v.x, v.y) }
            line.styleClass.add('diagram-preview')
            drawn << line
        }
        guides.each { Bounds b ->
            Point2D a = surface.toView(b.minX, b.minY), z = surface.toView(b.maxX, b.maxY)
            Line guide = new Line(crisp(a.x), crisp(a.y), crisp(z.x), crisp(z.y))
            guide.styleClass.add('diagram-guide')
            drawn << guide
        }
        if (rubberBand != null) drawn << box(rubberBand, 'diagram-rubber-band')
        getChildren().setAll(drawn)
        // drawn while laying out, after this frame's styles were worked out: without this they are black for a frame
        applyCss()
    }

    private Rectangle box(Bounds b, String style) {
        Point2D a = surface.toView(b.minX, b.minY)
        Rectangle r = new Rectangle(crisp(a.x), crisp(a.y), b.width * surface.zoom, b.height * surface.zoom)
        r.styleClass.add(style)
        r
    }

    private Ellipse oval(Bounds b) {
        Point2D c = surface.toView(b.centerX, b.centerY)
        Ellipse e = new Ellipse(c.x, c.y, b.width * surface.zoom / 2, b.height * surface.zoom / 2)
        e.styleClass.add('diagram-target')
        e
    }

    private Shape knob(Point2D at, String style, boolean round) {
        Point2D p = surface.toView(at.x, at.y)
        Shape s = round ? new Circle(p.x, p.y, 4) : new Rectangle(crisp(p.x) - 3.5d, crisp(p.y) - 3.5d, 7, 7)
        s.styleClass.add(style)
        s
    }

    private static double crisp(double v) { Math.floor(v) + 0.5d }

    static Bounds between(Point2D a, Point2D b) {
        new BoundingBox(Math.min(a.x, b.x), Math.min(a.y, b.y), Math.abs(a.x - b.x), Math.abs(a.y - b.y))
    }
}
