/*
 * SPDX-License-Identifier: Apache-2.0
 */
package groovyx.javafx.diagram

import groovy.transform.CompileStatic
import groovy.transform.PackageScope
import javafx.animation.Animation
import javafx.animation.KeyFrame
import javafx.animation.Timeline
import javafx.beans.property.ReadOnlyBooleanWrapper
import javafx.geometry.BoundingBox
import javafx.geometry.Bounds
import javafx.geometry.Point2D
import javafx.scene.Cursor
import javafx.scene.input.DataFormat
import javafx.scene.input.DragEvent
import javafx.scene.input.KeyCode
import javafx.scene.input.KeyEvent
import javafx.scene.input.MouseButton
import javafx.scene.input.MouseEvent
import javafx.scene.input.ScrollEvent
import javafx.scene.input.TransferMode
import javafx.scene.layout.Pane
import javafx.util.Duration

/** Turns the mouse and keyboard into edits. */
@CompileStatic
@PackageScope
class DiagramGestures {

    private static final double CLICK = 3   // pixels the mouse may wander and still have clicked

    /** Something the mouse is in the middle of doing. Nothing is recorded until it finishes. */
    private abstract class Gesture {
        String description
        final DiagramState before = DiagramState.of(surface)
        Point2D start      // where it began, in the diagram

        abstract void drag(Point2D p, MouseEvent e)
        void finish(Point2D p) { surface.commit(description, before) }
        void cancel() { before.restore(surface, DiagramState.of(surface)) }
        /** The button came up without the mouse having moved. */
        void click(MouseEvent e) {}
    }

    private final DiagramSurface surface
    private Gesture gesture
    private boolean moved
    private Point2D pressedAt        // in the view
    private MouseEvent lastDrag
    private boolean spaceDown
    private DiagramState nudgedFrom

    private boolean connecting
    private Closure connectorFactory
    private Object placing
    private boolean sticky
    Cursor toolCursor = Cursor.CROSSHAIR
    final ReadOnlyBooleanWrapper armed = new ReadOnlyBooleanWrapper(false)

    private final Timeline edgeScroll

    DiagramGestures(DiagramSurface surface) {
        this.surface = surface
        edgeScroll = new Timeline(new KeyFrame(Duration.millis(30), { scrollAtEdge() }))
        edgeScroll.cycleCount = Animation.INDEFINITE
    }

    void install(Pane view) {
        view.addEventHandler(MouseEvent.MOUSE_PRESSED) { MouseEvent e -> pressed(e) }
        view.addEventHandler(MouseEvent.MOUSE_DRAGGED) { MouseEvent e -> dragged(e) }
        view.addEventHandler(MouseEvent.MOUSE_RELEASED) { MouseEvent e -> released(e) }
        view.addEventHandler(MouseEvent.MOUSE_MOVED) { MouseEvent e -> hover(e) }
        view.addEventHandler(ScrollEvent.SCROLL) { ScrollEvent e -> scrolled(e) }
        view.addEventHandler(DragEvent.DRAG_OVER) { DragEvent e -> dragOver(e) }
        view.addEventHandler(DragEvent.DRAG_EXITED) { DragEvent e -> highlight(null) }
        view.addEventHandler(DragEvent.DRAG_DROPPED) { DragEvent e -> dropped(e) }
        surface.addEventHandler(KeyEvent.KEY_PRESSED) { KeyEvent e -> keyPressed(e) }
        surface.addEventHandler(KeyEvent.KEY_RELEASED) { KeyEvent e -> keyReleased(e) }
        surface.focusedProperty().addListener { a, b, focused -> if (!focused) { spaceDown = false; finishNudge() } }
    }

    // ---- tools

    void armConnect(Closure factory, boolean sticky) {
        reset()
        connecting = true
        connectorFactory = factory
        this.sticky = sticky
        surface.cursor = toolCursor
        armed.set(true)
    }

    void armPlace(Object data, boolean sticky) {
        reset()
        placing = data
        this.sticky = sticky
        surface.cursor = toolCursor
        armed.set(true)
    }

    void disarm() {
        reset()
        surface.cursor = Cursor.DEFAULT
        armed.set(false)
    }

    void setToolCursor(Cursor cursor) {
        toolCursor = cursor
        if (armed.get()) surface.cursor = cursor
    }

    private void reset() {
        connecting = false
        connectorFactory = null
        placing = null
        highlight(null)
    }

    private void used() { if (!sticky) disarm() }

    // ---- mouse

    private void pressed(MouseEvent e) {
        surface.requestFocus()
        if (gesture != null) return        // a second button during a drag
        finishNudge()
        pressedAt = new Point2D(e.x, e.y)
        moved = false
        Point2D p = surface.toDiagram(e.x, e.y)
        gesture = begin(p, e)
        gesture?.start = p
        if (gesture != null) e.consume()
    }

    private Gesture begin(Point2D p, MouseEvent e) {
        if (e.button == MouseButton.MIDDLE || (e.button == MouseButton.PRIMARY && spaceDown)) return new Pan()
        if (e.button == MouseButton.SECONDARY) {
            // so that a context menu is about what was clicked
            DiagramElement under = surface.connectorAt(p.x, p.y) ?: surface.shapeAt(p.x, p.y)
            if (under == null) surface.clearSelection()
            else if (!under.selected) surface.select(surface.withGroup(under))
            return null
        }
        if (e.button != MouseButton.PRIMARY) return null
        if (placing != null) return new Place()
        if (connecting) {
            DiagramShape from = surface.connectableAt(p.x, p.y)
            return from == null ? null : new Connect(from, p)
        }

        DiagramOverlay.Handle handle = handleAt(p)
        if (handle != null) return new Resize(surface.overlay.sizable(), handle)

        DiagramConnector only = surface.overlay.onlyConnector()
        if (only != null && only.points) {
            double reach = 6 / surface.zoom
            if (only.points[0].distance(p) <= reach) return new Reconnect(only, true)
            if (only.points[-1].distance(p) <= reach) return new Reconnect(only, false)
            int bend = only.bends.findIndexOf { Point2D b -> b.distance(p) <= reach }
            if (bend >= 0) return new Bend(only, bend, false)
        }

        for (DiagramConnector c : surface.connectors.reverse()) {
            for (ConnectorLabel label : c.labels) {
                if (label.visible && label.text && label.boundsInParent.contains(p)) {
                    surface.select(c)
                    return new MoveLabel(c, label, p)
                }
            }
        }

        boolean adding = e.shiftDown || e.shortcutDown
        DiagramConnector line = surface.connectorAt(p.x, p.y)
        DiagramElement hit = line ?: surface.shapeAt(p.x, p.y)
        if (hit == null) return new RubberBand(adding ? new ArrayList<DiagramElement>(surface.selection) : [])

        if (e.clickCount == 2) {       // reaches inside a group
            surface.select(hit)
            surface.onOpen?.call(hit)
            return null
        }
        List<DiagramElement> wanted = surface.withGroup(hit)
        if (adding) {
            List<DiagramElement> now = new ArrayList<>(surface.selection)
            if (hit.selected) now.removeAll(wanted) else now.addAll(wanted)
            surface.select(now)
            if (!hit.selected) return null
        } else if (!hit.selected) {
            surface.select(wanted)
        }
        if (line != null && surface.selection.size() == 1) return new Bend(line, line.bendIndexAt(p), true)
        new Move(hit, adding)
    }

    private void dragged(MouseEvent e) {
        if (gesture == null) return
        e.consume()
        if (!moved && pressedAt.distance(e.x, e.y) <= CLICK) return
        moved = true
        lastDrag = e
        drag(e)
        boolean outside = e.x < 0 || e.y < 0 || e.x > surface.width || e.y > surface.height
        if (outside && !(gesture instanceof Pan)) edgeScroll.play() else edgeScroll.stop()
    }

    private void drag(MouseEvent e) {
        gesture.drag(surface.toDiagram(e.x, e.y), e)
        surface.requestLayout()
    }

    /** Keep going while the mouse is held beyond the edge. */
    private void scrollAtEdge() {
        if (gesture == null || lastDrag == null) { edgeScroll.stop(); return }
        double x = lastDrag.x, y = lastDrag.y
        double dx = x < 0 ? -x : x > surface.width ? surface.width - x : 0
        double dy = y < 0 ? -y : y > surface.height ? surface.height - y : 0
        surface.panBy(Math.max(-20d, Math.min(20d, dx)), Math.max(-20d, Math.min(20d, dy)))
        drag(lastDrag)
    }

    private void released(MouseEvent e) {
        if (gesture == null) return
        e.consume()
        Gesture ending = gesture
        stop()
        try {
            if (moved) ending.finish(surface.toDiagram(e.x, e.y)) else ending.click(e)
        } finally {
            surface.requestLayout()
        }
    }

    private void stop() {
        gesture = null
        lastDrag = null
        edgeScroll.stop()
        surface.overlay.clear()
    }

    private void hover(MouseEvent e) {
        Point2D p = surface.toDiagram(e.x, e.y)
        if (connecting) highlight(surface.connectableAt(p.x, p.y))
        if (armed.get()) return
        DiagramOverlay.Handle h = handleAt(p)
        Cursor cursor = Cursor.DEFAULT
        if (h != null) {
            cursor = h.across == 0 ? Cursor.V_RESIZE : h.down == 0 ? Cursor.H_RESIZE :
                    h.across == h.down ? Cursor.NW_RESIZE : Cursor.NE_RESIZE
        } else if (surface.connectorAt(p.x, p.y) != null) {
            cursor = Cursor.HAND
        } else if (surface.shapeAt(p.x, p.y)?.movable) {
            cursor = Cursor.MOVE
        }
        surface.cursor = cursor
    }

    private DiagramOverlay.Handle handleAt(Point2D p) {
        double reach = 6 / surface.zoom
        surface.overlay.handles().findAll { DiagramOverlay.Handle h ->
            Math.abs(h.at.x - p.x) <= reach && Math.abs(h.at.y - p.y) <= reach
        }.min { DiagramOverlay.Handle h -> h.at.distance(p) }
    }

    private void highlight(DiagramShape shape) {
        if (surface.overlay.highlighted.is(shape)) return
        surface.overlay.highlighted = shape
        surface.requestLayout()
    }

    private void scrolled(ScrollEvent e) {
        if (e.shortcutDown) {
            if (e.deltaY != 0) surface.zoomAt(surface.zoom * Math.pow(1.1d, e.deltaY / 40), e.x, e.y)
        } else {
            surface.panBy(e.deltaX, e.deltaY)
        }
        e.consume()
    }

    // ---- drag and drop

    private DataFormat formatOf(DragEvent e) { surface.dropFormats.find { DataFormat f -> e.dragboard.hasContent(f) } }

    private void dragOver(DragEvent e) {
        DataFormat format = formatOf(e)
        if (format == null || surface.onDrop == null) return
        e.acceptTransferModes(TransferMode.COPY_OR_MOVE)
        aimDrop(e.dragboard.getContent(format), surface.toDiagram(e.x, e.y), format)
        e.consume()
    }

    void aimDrop(Object data, Point2D p, DataFormat format) {
        DiagramDrop drop = surface.dropFor(data, p.x, p.y, format)
        highlight(drop.target != null && surface.dropRule?.call(drop) ? drop.target : null)
    }

    private void dropped(DragEvent e) {
        highlight(null)
        DataFormat format = formatOf(e)
        if (format == null) return
        Point2D p = surface.toDiagram(e.x, e.y)
        surface.dropAt(e.dragboard.getContent(format), p.x, p.y, format)
        surface.requestFocus()
        e.dropCompleted = true
        e.consume()
    }

    // ---- keyboard

    private void keyPressed(KeyEvent e) {
        if (!e.target.is(surface)) return      // it was meant for a text field on one of the shapes
        if (e.code == KeyCode.ESCAPE) {
            if (gesture != null) {
                Gesture stopped = gesture
                stop()
                stopped.cancel()
                surface.requestLayout()
            } else if (armed.get()) {
                disarm()
            } else if (!surface.selection.isEmpty()) {
                surface.clearSelection()
            } else {
                return                          // let Escape close a dialog the surface is in
            }
            e.consume()
            return
        }
        if (gesture != null) return
        if (e.code == KeyCode.SPACE) {
            spaceDown = true
            e.consume()
        } else if (e.code.arrowKey && !e.shortcutDown && !e.altDown) {
            nudge(e)
            e.consume()
        } else {
            def action = surface.actions.find { it.accelerator.match(e) } ?:
                    (e.code == KeyCode.BACK_SPACE ? surface.deleteAction : null)
            if (action == null) return
            finishNudge()
            action.fire()
            e.consume()
        }
    }

    private void keyReleased(KeyEvent e) {
        if (e.code == KeyCode.SPACE) spaceDown = false
        if (e.code.arrowKey) finishNudge()
    }

    /** Holding an arrow key down is one step, however far it goes. */
    private void nudge(KeyEvent e) {
        List<DiagramShape> shapes = surface.selectedShapes.findAll { it.movable }
        if (shapes.isEmpty()) return
        if (nudgedFrom == null) nudgedFrom = DiagramState.of(surface)
        double step = e.shiftDown ? surface.gridSize : 1
        double dx = e.code == KeyCode.LEFT ? -step : e.code == KeyCode.RIGHT ? step : 0
        double dy = e.code == KeyCode.UP ? -step : e.code == KeyCode.DOWN ? step : 0
        shapes.each { it.relocate(it.layoutX + dx, it.layoutY + dy) }
        connectorsBetween(shapes).each { c -> c.bends = c.bends.collect { it.add(dx, dy) } }
        surface.requestLayout()
    }

    private void finishNudge() {
        DiagramState from = nudgedFrom
        nudgedFrom = null
        if (from != null) surface.commit('Move', from)
    }

    private List<DiagramConnector> connectorsBetween(Collection<DiagramShape> shapes) {
        surface.connectors.findAll { it.bends && shapes.contains(it.source) && shapes.contains(it.target) }
    }

    // ---- snapping

    private Snapper snapperWithout(Collection<DiagramShape> moving) {
        Bounds seen = surface.visibleArea
        List<Bounds> others = surface.shapes.findAll { !moving.contains(it) && it.box.intersects(seen) }.collect { it.box }
        new Snapper(others, 6 / surface.zoom)
    }

    private double toGrid(double v) { Math.round(v / surface.gridSize) * surface.gridSize }

    private static Bounds guideAcross(Snapper.Nudge n, Bounds box) {
        double top = Math.min(box.minY, n.other.minY), bottom = Math.max(box.maxY, n.other.maxY)
        new BoundingBox(n.at, top, 0, bottom - top)
    }

    private static Bounds guideDown(Snapper.Nudge n, Bounds box) {
        double left = Math.min(box.minX, n.other.minX), right = Math.max(box.maxX, n.other.maxX)
        new BoundingBox(left, n.at, right - left, 0)
    }

    // ---- the gestures

    private class Pan extends Gesture {
        Point2D last = pressedAt
        void drag(Point2D p, MouseEvent e) {
            surface.panBy(e.x - last.x, e.y - last.y)
            last = new Point2D(e.x, e.y)
        }
        void finish(Point2D p) {}
        void cancel() {}
    }

    private class Place extends Gesture {
        void drag(Point2D p, MouseEvent e) {
            aimDrop(placing, p, null)
            surface.overlay.rubberBand = surface.overlay.highlighted == null ? drawnTo(p) : null
        }
        void finish(Point2D p) { place(p, drawnTo(p)) }
        void click(MouseEvent e) { place(start, null) }

        /** The box from where the mouse went down, or null if it is too small to have been meant. */
        private Bounds drawnTo(Point2D p) {
            boolean grid = surface.snapToGrid
            Point2D a = grid ? new Point2D(toGrid(start.x), toGrid(start.y)) : new Point2D(Math.round(start.x), Math.round(start.y))
            Point2D b = grid ? new Point2D(toGrid(p.x), toGrid(p.y)) : new Point2D(Math.round(p.x), Math.round(p.y))
            Bounds box = DiagramOverlay.between(a, b)
            box.width * surface.zoom >= 10 && box.height * surface.zoom >= 10 ? box : null
        }

        private void place(Point2D p, Bounds drawn) {
            Object data = placing
            used()
            surface.dropAt(data, p.x, p.y, null, drawn)
        }
        void cancel() {}
    }

    private class RubberBand extends Gesture {
        final List<DiagramElement> already
        RubberBand(List<DiagramElement> already) { this.already = already }

        void drag(Point2D p, MouseEvent e) {
            Bounds band = DiagramOverlay.between(start, p)
            surface.overlay.rubberBand = band
            List<DiagramElement> inside = new ArrayList<>(already)
            surface.shapes.each { if (band.contains(it.box)) inside.addAll(surface.withGroup(it)) }
            surface.connectors.each { c -> if (c.points && c.points.every { band.contains(it) }) inside << c }
            surface.select(inside)
        }
        void finish(Point2D p) {}
        void click(MouseEvent e) { surface.select(already) }
        void cancel() { surface.select(already) }
    }

    private class Move extends Gesture {
        final DiagramElement clicked
        final boolean adding
        final List<DiagramShape> shapes = surface.selectedShapes.findAll { it.movable }
        final List<Point2D> places = shapes.collect { DiagramShape s -> new Point2D(s.layoutX, s.layoutY) }
        final Bounds box = Snapper.union(shapes.collect { DiagramShape s -> s.box })
        final List<DiagramConnector> lines = connectorsBetween(shapes)
        final List<List<Point2D>> bends = lines.collect { DiagramConnector c -> c.bends }
        final Snapper snapper = snapperWithout(shapes)

        Move(DiagramElement clicked, boolean adding) {
            this.clicked = clicked
            this.adding = adding
            description = 'Move'
        }

        void drag(Point2D p, MouseEvent e) {
            if (shapes.isEmpty()) return
            double dx = Math.round(p.x - start.x), dy = Math.round(p.y - start.y)
            List<Bounds> guides = []
            if (!e.altDown) {
                Bounds at = new BoundingBox(box.minX + dx, box.minY + dy, box.width, box.height)
                Snapper.Nudge across = surface.snapToShapes ? snapper.across(at) : new Snapper.Nudge()
                Snapper.Nudge down = surface.snapToShapes ? snapper.down(at) : new Snapper.Nudge()
                if (across.at != null) dx += across.by
                else if (surface.snapToGrid) dx = toGrid(at.minX) - box.minX
                if (down.at != null) dy += down.by
                else if (surface.snapToGrid) dy = toGrid(at.minY) - box.minY
                at = new BoundingBox(box.minX + dx, box.minY + dy, box.width, box.height)
                if (across.at != null) guides << guideAcross(across, at)
                if (down.at != null) guides << guideDown(down, at)
            }
            shapes.eachWithIndex { DiagramShape s, int i -> s.relocate(places[i].x + dx, places[i].y + dy) }
            lines.eachWithIndex { DiagramConnector c, int i -> c.bends = bends[i].collect { it.add(dx, dy) } }
            surface.overlay.guides = guides
        }

        void click(MouseEvent e) {
            // A plain click on one of several selected shapes leaves only that one, or its group
            if (!adding) surface.select(surface.withGroup(clicked))
        }
    }

    private class Resize extends Gesture {
        final DiagramShape shape
        final DiagramOverlay.Handle handle
        final Bounds box
        final Snapper snapper

        Resize(DiagramShape shape, DiagramOverlay.Handle handle) {
            this.shape = shape
            this.handle = handle
            box = shape.box
            snapper = snapperWithout([shape])
            description = 'Resize'
        }

        void drag(Point2D p, MouseEvent e) {
            List<Bounds> guides = []
            double x = box.minX, y = box.minY, w = box.width, h = box.height
            if (handle.across != 0) {
                double edge = (handle.across > 0 ? box.maxX : box.minX) + Math.round(p.x - start.x)
                Snapper.Nudge n = new Snapper.Nudge()
                if (!e.altDown) {
                    if (surface.snapToShapes) n = snapper.edgeAcross(edge)
                    edge = n.at != null ? n.at : surface.snapToGrid ? toGrid(edge) : edge
                }
                w = Math.max(shape.minWidth(-1), handle.across > 0 ? edge - box.minX : box.maxX - edge)
                if (handle.across < 0) x = box.maxX - w
                if (n.at != null) guides << guideAcross(n, box)
            }
            if (handle.down != 0) {
                double edge = (handle.down > 0 ? box.maxY : box.minY) + Math.round(p.y - start.y)
                Snapper.Nudge n = new Snapper.Nudge()
                if (!e.altDown) {
                    if (surface.snapToShapes) n = snapper.edgeDown(edge)
                    edge = n.at != null ? n.at : surface.snapToGrid ? toGrid(edge) : edge
                }
                h = Math.max(shape.minHeight(-1), handle.down > 0 ? edge - box.minY : box.maxY - edge)
                if (handle.down < 0) y = box.maxY - h
                if (n.at != null) guides << guideDown(n, box)
            }
            // A side that isn't being dragged keeps following the content if it did before
            shape.geometry = new ShapeGeometry(x, y, handle.across != 0 ? w : shape.prefWidth, handle.down != 0 ? h : shape.prefHeight)
            surface.overlay.guides = guides
        }
    }

    /** Dragging from a shape, looking for another to attach to. */
    private abstract class Attach extends Gesture {
        DiagramShape found
        Point2D foundAnchor

        /** @param at the pointer, and {@code from} where the other end is */
        protected void aim(Point2D at, Point2D from) {
            found = surface.connectableAt(at.x, at.y)
            foundAnchor = found?.anchorAt(at.x, at.y, 8 / surface.zoom)
            surface.overlay.highlighted = found
            surface.overlay.preview = [from, foundAnchor != null ? found.pointAt(foundAnchor) : at]
        }
    }

    private class Connect extends Attach {
        final DiagramShape from
        final Point2D anchor

        Connect(DiagramShape from, Point2D p) {
            this.from = from
            anchor = from.anchorAt(p.x, p.y, 8 / surface.zoom)
            description = 'Connect'
        }

        void drag(Point2D p, MouseEvent e) {
            aim(p, anchor != null ? from.pointAt(anchor) : start)
            if (found != null && !surface.mayConnect(from, found)) {
                found = null
                surface.overlay.highlighted = null
            }
        }

        void finish(Point2D p) {
            if (found == null) return        // let go over empty space: nothing is made, and the tool stays ready
            Closure factory = connectorFactory
            used()
            DiagramConnector made = (factory != null ? factory.call(from, found) : new DiagramConnector(from, found)) as DiagramConnector
            if (made == null) return
            if (made.sourceAnchor == null) made.sourceAnchor = anchor
            if (made.targetAnchor == null) made.targetAnchor = foundAnchor
            surface.load(made)
            surface.commit(description, before)
            surface.select(made)
        }
        void cancel() {}
    }

    private class Reconnect extends Attach {
        final DiagramConnector connector
        final boolean atSource

        Reconnect(DiagramConnector connector, boolean atSource) {
            this.connector = connector
            this.atSource = atSource
            description = 'Reconnect'
        }

        void drag(Point2D p, MouseEvent e) {
            aim(p, atSource ? connector.points[-1] : connector.points[0])
            if (found == null) return
            boolean same = found.is(atSource ? connector.source : connector.target)
            if (!same && !(atSource ? surface.mayConnect(found, connector.target) : surface.mayConnect(connector.source, found))) {
                found = null
                surface.overlay.highlighted = null
            }
        }

        void finish(Point2D p) {
            if (found == null) return        // stays attached where it was
            if (atSource) {
                connector.source = found
                connector.sourceAnchor = foundAnchor
            } else {
                connector.target = found
                connector.targetAnchor = foundAnchor
            }
            super.finish(p)
        }
    }

    private class Bend extends Gesture {
        final DiagramConnector connector
        final int index
        final boolean fresh
        final List<Point2D> was

        Bend(DiagramConnector connector, int index, boolean fresh) {
            this.connector = connector
            this.index = index
            this.fresh = fresh
            was = connector.bends
            description = 'Bend line'
        }

        void drag(Point2D p, MouseEvent e) {
            List<Point2D> bends = new ArrayList<>(was)
            if (fresh) bends.add(index, p) else bends[index] = p
            connector.bends = bends
        }

        void finish(Point2D p) {
            // A bend that has been pulled straight is gone
            List<Point2D> bends = connector.bends
            Point2D before = index > 0 ? bends[index - 1] : connector.points[0]
            Point2D after = index < bends.size() - 1 ? bends[index + 1] : connector.points[-1]
            if (Lines.distanceToSegment(bends[index], before, after) <= 5 / surface.zoom) {
                List<Point2D> fewer = new ArrayList<>(bends)
                fewer.remove(index)
                connector.bends = fewer
            }
            super.finish(p)
        }
    }

    private class MoveLabel extends Gesture {
        final DiagramConnector connector
        final ConnectorLabel label
        final Point2D grip      // from the pointer to the centre of the label

        MoveLabel(DiagramConnector connector, ConnectorLabel label, Point2D p) {
            this.connector = connector
            this.label = label
            Bounds b = label.boundsInParent
            grip = new Point2D(b.centerX, b.centerY).subtract(p)
            description = 'Move label'
        }

        void drag(Point2D p, MouseEvent e) {
            label.offset = connector.offsetFor(label, p.add(grip))
            connector.placeLabels()
        }
    }
}
