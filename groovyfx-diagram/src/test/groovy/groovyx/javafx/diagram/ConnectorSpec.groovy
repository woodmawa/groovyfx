/*
 * SPDX-License-Identifier: Apache-2.0
 */
package groovyx.javafx.diagram

import javafx.geometry.Point2D
import javafx.scene.input.KeyCode

import static groovyx.javafx.diagram.DiagramConnector.Mark
import static groovyx.javafx.diagram.DiagramConnector.Routing.ORTHOGONAL

class ConnectorSpec extends DiagramSpec {

    def "a line runs from edge to edge and follows the shapes"() {
        given:
        def a = shape('a', 0, 0)
        def b = shape('b', 300, 0)
        def line = connect(a, b)
        expect: near(line.points[0], 100, 30) && near(line.points[1], 300, 30)

        when: fx { b.relocate(300, 300) }
        then:
        line.points[0].y > 30
        line.points[1].x < 350
    }

    def "a line stops at the edge of an oval"() {
        given:
        def a = shape('a', 0, 0)
        def b = shape('b', 300, 0)
        fx { b.outline = DiagramShape.Outline.ELLIPSE; a.relocate(0, 200) }
        def line = connect(a, b)
        def end = line.points[-1], c = b.centre
        expect: Math.abs(Math.pow((end.x - c.x) / 50, 2) + Math.pow((end.y - c.y) / 30, 2) - 1) < 0.01
    }

    def "shapes that are nearly in line get a level line"() {
        given: def line = connect(shape('a', 0, 0), shape('b', 300, offset))
        expect: (line.points[0].y == line.points[1].y) == level
        where:
        offset || level
        10     || true
        17     || false
    }

    def "a connector is drawn by dragging from one shape to another"() {
        given:
        def a = shape('a', 0, 0)
        def b = shape('b', 300, 0)
        when:
        fx { surface.armConnect { from, to -> new DiagramConnector(from, to).tap { targetMark = Mark.ARROW } } }
        drag(30, 20, 330, 40)
        then:
        surface.connectors*.targetMark == [Mark.ARROW]
        surface.connectors[0].targetAnchor == null
        chosen == [null]
        steps == ['Connect']
        !surface.armed
        when: undo()
        then: surface.connectors == []
    }

    def "letting go over empty space makes nothing, and the tool stays ready"() {
        given: shape('a', 0, 0)
        when:
        fx { surface.armConnect() }
        drag(50, 30, 400, 300)
        then:
        surface.connectors == []
        steps == []
        surface.armed
        when: key(KeyCode.ESCAPE)
        then: !surface.armed
    }

    def "a shape the rule refuses is not a target"() {
        given:
        def a = shape('a', 0, 0)
        def b = shape('b', 300, 0)
        surface.connectionRule = { from, to -> to.id != 'b' }
        when:
        fx { surface.armConnect() }
        press(50, 30)
        moveTo(350, 30)
        then: surface.overlay.highlighted == null
        when: release(350, 30)
        then: surface.connectors == []
    }

    def "an end dropped on an attachment point is pinned there"() {
        given:
        def a = shape('a', 0, 0)
        def b = shape('b', 300, 200)
        when:
        fx { surface.armConnect() }
        drag(50, 30, 347, 203)
        then:
        surface.connectors[0].targetAnchor == new Point2D(0.5, 0)
        near(surface.connectors[0].points[-1], 350, 200)
        when: fx { a.relocate(600, 400) }
        then: near(surface.connectors[0].points[-1], 350, 200)
    }

    def "an end can be moved to another shape, and stays put if dropped on nothing"() {
        given:
        def a = shape('a', 0, 0)
        def b = shape('b', 300, 0)
        def c = shape('c', 300, 300)
        def line = connect(a, b)
        fx { surface.select(line); settle() }

        when: drag(300, 30, 330, 320)
        then: line.target.is(c)
        when: undo()
        then: line.target.is(b)

        when: drag(300, 30, 500, 500)
        then:
        line.target.is(b)
        steps == []
    }

    def "dragging a line bends it, and pulling the bend straight removes it"() {
        given: def line = connect(shape('a', 0, 0), shape('b', 300, 0))
        when: drag(200, 30, 200, 130)
        then:
        line.bends == [new Point2D(200, 130)]
        line.points.size() == 3
        steps == ['Bend line']

        when: drag(200, 130, 200, 32)
        then: line.bends == []
        when:
        undo()
        undo()
        then: line.bends == []
        when: redo()
        then: line.bends.size() == 1
    }

    def "bends move with the shapes at both ends"() {
        given:
        def a = shape('a', 0, 0)
        def b = shape('b', 300, 0)
        def line = connect(a, b)
        fx { line.bends = [new Point2D(200, 150)]; surface.select(a, b) }
        when: drag(50, 30, 70, 40)
        then: line.bends == [new Point2D(220, 160)]
        when: undo()
        then: line.bends == [new Point2D(200, 150)]
    }

    def "right-angled lines only ever run level or upright"() {
        given:
        def a = shape('a', 200, 200)
        def b = shape('b', x, y)
        def line = connect(a, b)
        fx { line.routing = ORTHOGONAL; line.bends = bends.collect { new Point2D(it[0], it[1]) } }
        def p = line.points
        expect:
        (1..<p.size()).every { Math.abs(p[it].x - p[it - 1].x) < 0.05 || Math.abs(p[it].y - p[it - 1].y) < 0.05 }
        b.covers(p[-1].x, p[-1].y, 0.1)
        a.covers(p[0].x, p[0].y, 0.1)
        where:
        x   | y   | bends
        500 | 400 | []
        500 | 210 | []
        210 | 500 | []
        0   | 20  | []
        240 | 300 | []
        500 | 400 | [[350, 100]]
        500 | 400 | [[250, 420], [400, 350]]
    }

    def "a line from a shape to itself loops outside it, if the rule allows one"() {
        given: def a = shape('a', 0, 0)
        when: def line = connect(a, a)
        then:
        line.points.size() == 4
        line.points[1].x > 100
        when: fx { a.relocate(50, 50) }
        then: line.points[1].x > 150
    }

    def "a label can be dragged, and keeps its place beside the line"() {
        given:
        def a = shape('a', 0, 0)
        def b = shape('b', 300, 0)
        def line = connect(a, b)
        def label = fx { def l = line.addLabel('uses'); settle(); l }
        def box = label.boundsInParent

        expect: "to begin with it sits just above the line"
        box.maxY <= 30 && box.maxY > 20

        when: drag(box.centerX, box.centerY, box.centerX + 20, box.centerY + 40)
        then:
        Math.abs(label.boundsInParent.centerY - (box.centerY + 40)) < 1
        steps == ['Move label']

        when: fx { a.relocate(0, 100); b.relocate(300, 100) }
        then: Math.abs(label.boundsInParent.centerY - (box.centerY + 140)) < 1
        when:
        fx { a.relocate(0, 0); b.relocate(300, 0) }
        undo()
        then: Math.abs(label.boundsInParent.centerY - box.centerY) < 1
    }
}
