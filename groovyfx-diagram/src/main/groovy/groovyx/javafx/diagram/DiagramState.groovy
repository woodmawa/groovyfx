/*
 * SPDX-License-Identifier: Apache-2.0
 */
package groovyx.javafx.diagram

import groovy.transform.Canonical
import groovy.transform.CompileStatic
import groovy.transform.PackageScope
import javafx.geometry.Point2D
import javafx.scene.paint.Color

/** What a surface looked like at one moment. Two of these make an undo step. */
@CompileStatic
@PackageScope
class DiagramState {

    @Canonical static class ShapeState { ShapeGeometry geometry; String groupId; Color fill, stroke; DiagramLook look; Map<String, Object> options }

    @Canonical static class ConnectorState {
        DiagramShape source, target
        Point2D sourceAnchor, targetAnchor
        List<Point2D> bends
        List<Point2D> labelOffsets
        Color stroke
        DiagramLook look
    }

    // In stacking order
    final Map<DiagramShape, ShapeState> shapes = new LinkedHashMap<>()
    final Map<DiagramConnector, ConnectorState> connectors = new LinkedHashMap<>()

    static DiagramState of(DiagramSurface surface) {
        DiagramState state = new DiagramState()
        surface.shapes.each { DiagramShape s -> state.shapes[s] = new ShapeState(s.geometry, s.groupId, s.fill, s.stroke, s.look, s.options) }
        surface.connectors.each { DiagramConnector c ->
            state.connectors[c] = new ConnectorState(c.source, c.target, c.sourceAnchor, c.targetAnchor, c.bends,
                    c.labels.collect { ConnectorLabel l -> l.offset }, c.stroke, c.look)
        }
        state
    }

    DiagramEdit changesTo(DiagramState later, String description) {
        DiagramEdit edit = new DiagramEdit(description: description)
        Set<DiagramElement> before = elements(), after = later.elements()
        edit.added = after.findAll { !before.contains(it) } as List<DiagramElement>
        edit.removed = before.findAll { !after.contains(it) } as List<DiagramElement>
        shapes.each { s, state -> if (later.shapes.containsKey(s) && later.shapes[s] != state) edit.changed << s }
        connectors.each { c, state -> if (later.connectors.containsKey(c) && later.connectors[c] != state) edit.changed << c }
        List<DiagramShape> stayed = shapes.keySet().findAll { later.shapes.containsKey(it) } as List<DiagramShape>
        edit.reordered = stayed != (later.shapes.keySet().findAll { shapes.containsKey(it) } as List<DiagramShape>)
        edit
    }

    private Set<DiagramElement> elements() {
        Set<DiagramElement> all = Collections.newSetFromMap(new IdentityHashMap<DiagramElement, Boolean>())
        all.addAll(shapes.keySet())
        all.addAll(connectors.keySet())
        all
    }

    /**
     * Go to this state from {@code from}. Only what differs between the two is touched, so anything
     * the application has changed in the meantime stays as it is.
     */
    void restore(DiagramSurface surface, DiagramState from) {
        List<DiagramShape> order = shapes.keySet() as List<DiagramShape>
        if (order != (from.shapes.keySet() as List<DiagramShape>)) {
            order.addAll(surface.shapes.findAll { !shapes.containsKey(it) && !from.shapes.containsKey(it) })
            surface.arrangeShapes(order)
        }
        List<DiagramConnector> lines = connectors.keySet() as List<DiagramConnector>
        if (lines != (from.connectors.keySet() as List<DiagramConnector>)) {
            lines.addAll(surface.connectors.findAll { !connectors.containsKey(it) && !from.connectors.containsKey(it) })
            surface.arrangeConnectors(lines)
        }
        shapes.each { s, state ->
            if (from.shapes[s] == state) return
            s.geometry = state.geometry
            s.groupId = state.groupId
            if (s.fill != state.fill) s.fill = state.fill
            if (s.stroke != state.stroke) s.stroke = state.stroke
            if (s.look != state.look) s.look = state.look
            s.options = state.options
        }
        connectors.each { c, state ->
            if (from.connectors[c] == state) return
            c.source = state.source
            c.target = state.target
            c.sourceAnchor = state.sourceAnchor
            c.targetAnchor = state.targetAnchor
            c.bends = state.bends
            if (c.stroke != state.stroke) c.stroke = state.stroke
            if (c.look != state.look) c.look = state.look
            c.labels.eachWithIndex { ConnectorLabel l, int i -> if (i < state.labelOffsets.size()) l.offset = state.labelOffsets[i] }
            c.placeLabels()
        }
    }
}
