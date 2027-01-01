/*
 * SPDX-License-Identifier: Apache-2.0
 */
package groovyx.javafx.diagram

import groovy.json.JsonOutput
import groovy.json.JsonSlurper
import javafx.scene.control.Label
import javafx.scene.input.KeyCode
import javafx.scene.input.KeyEvent
import javafx.scene.input.MouseButton

class EditingSpec extends DiagramSpec {

    // ---- selection

    def "click, shift-click and a click on nothing"() {
        given:
        shape('a', 50, 50)
        shape('b', 250, 50)

        when: click(100, 80)
        then: chosen == ['a']
        when: click(300, 80, [shift: true])
        then: chosen == ['a', 'b']
        when: click(100, 80, [shift: true])
        then: chosen == ['b']
        when: click(300, 300)
        then: chosen == []
    }

    def "a drag over empty space selects what it surrounds completely"() {
        given:
        def a = shape('a', 50, 50)
        def b = shape('b', 250, 50)
        shape('c', 450, 50)
        connect(a, b)

        when: drag(20, 20, 500, 200)
        then: chosen as Set == ['a', 'b', 'a-b'] as Set
    }

    def "clicking one of several selected shapes leaves just that one"() {
        given:
        shape('a', 50, 50)
        shape('b', 250, 50)
        fx { surface.selectAll() }

        when: click(100, 80)
        then: chosen == ['a']
    }

    def "a right click selects what is under it, for a context menu"() {
        given: shape('a', 50, 50)
        when: click(100, 80, [button: MouseButton.SECONDARY])
        then: chosen == ['a']
    }

    def "a double click opens"() {
        given:
        shape('a', 50, 50)
        def opened = []
        surface.onOpen = { opened << it.id }
        when:
        click(100, 80)
        click(100, 80, [count: 2])
        then: opened == ['a']
    }

    // ---- moving and resizing

    def "a drag moves every selected shape, as one step to undo"() {
        given:
        def a = shape('a', 50, 50)
        def b = shape('b', 250, 50)
        fx { surface.select(a, b) }

        when: drag(100, 80, 130, 120)
        then:
        at(a)[0..1] == [80, 90]
        at(b)[0..1] == [280, 90]
        steps == ['Move']

        when: undo()
        then: [at(a)[0..1], at(b)[0..1]] == [[50, 50], [250, 50]]
        when: redo()
        then: [at(a)[0..1], at(b)[0..1]] == [[80, 90], [280, 90]]
    }

    def "a wobble while clicking doesn't move anything"() {
        given: def a = shape('a', 50, 50)
        when: drag(100, 80, 102, 81)
        then:
        at(a)[0..1] == [50, 50]
        steps == []
    }

    def "Escape in the middle of a drag puts everything back and leaves no undo step"() {
        given: def a = shape('a', 50, 50)
        when:
        press(100, 80)
        moveTo(200, 200)
        key(KeyCode.ESCAPE)
        release(200, 200)
        then:
        at(a) == [50, 50, 100, 60]
        steps == []
    }

    def "moving one shape over another is only visual"() {
        given:
        def gateway = shape('gateway', 300, 100, 200, 200)
        def proxy = shape('proxy', 50, 100)
        when:
        drag(100, 130, 350, 150)
        drag(480, 280, 500, 300)
        then: "the one underneath moves without taking the other along"
        at(gateway)[0..1] == [320, 120]
        at(proxy)[0..1] == [300, 120]
    }

    def "a corner handle resizes, and the other corner stays"() {
        given:
        def a = shape('a', 100, 100)
        fx { surface.select(a); settle() }

        when: drag(100, 100, 80, 70)
        then: at(a) == [80, 70, 120, 90]
        when: undo()
        then: at(a) == [100, 100, 100, 60]
    }

    def "a shape can't be resized through itself"() {
        given:
        def a = shape('a', 100, 100)
        fx { surface.select(a); settle() }
        when: drag(100, 130, 400, 130)
        then: at(a) == [180, 100, 20, 60]
    }

    def "a side nobody has resized keeps following the text"() {
        given:
        def label = new Label('Short')
        def a = new DiagramShape(100, 100, -1, -1, label)
        fx { surface.load(a); settle(); surface.select(a); settle() }
        double height = a.height, width = a.width

        when: "only the width is dragged"
        drag(100 + width, 100 + height / 2, 300, 100 + height / 2)
        then:
        a.width == 200
        a.prefHeight == -1

        when:
        fx { label.text = 'One\nTwo\nThree\nFour'; settle() }
        then:
        a.width == 200
        a.height > height * 1.8
    }

    def "holding an arrow key is one step"() {
        given:
        def a = shape('a', 100, 100)
        fx { surface.select(a) }
        when:
        5.times { key(KeyCode.RIGHT) }
        key(KeyCode.RIGHT, [:], KeyEvent.KEY_RELEASED)
        then:
        a.layoutX == 105
        steps == ['Move']
        when: undo()
        then: a.layoutX == 100
    }

    // ---- snapping

    def "a shape dragged near another lands edge to edge"() {
        given:
        shape('gateway', 300, 100, 200, 200)
        def proxy = shape('proxy', 50, 180)

        when: "its right side stops 4 short of the gateway's left side"
        drag(100, 210, 246, 250, [:])
        then: proxy.box.maxX == 300

        when: undo()
        and: "the same drag with Alt held"
        drag(100, 210, 246, 250, [alt: true])
        then: proxy.box.maxX == 296
    }

    def "a guide line shows while edges are lined up"() {
        given:
        shape('gateway', 300, 100, 200, 200)
        shape('proxy', 50, 180)
        when:
        press(100, 210)
        moveTo(246, 250)
        then: surface.overlay.guides*.minX == [300]
        when: release(246, 250)
        then: surface.overlay.guides == []
    }

    def "resizing snaps the edge that is moving"() {
        given:
        def a = shape('a', 100, 100)
        shape('b', 300, 300)
        fx { surface.select(a); settle() }
        when: drag(200, 130, 297, 130, [:])
        then: at(a) == [100, 100, 200, 60]
    }

    def "snapping to the grid"() {
        given:
        def a = shape('a', 100, 100)
        surface.snapToGrid = true
        when: drag(150, 130, 183, 158, [:])
        then: at(a)[0..1] == [140, 120]
    }

    // ---- stacking, grouping, deleting

    def "stacking order decides which shape is clicked, and can be undone"() {
        given:
        def a = shape('a', 100, 100)
        def b = shape('b', 150, 120)
        when: click(170, 140)
        then: chosen == ['b']
        when: fx { surface.sendToBack() }
        and: click(170, 140)
        then: chosen == ['a']
        when: undo()
        then: surface.shapes == [a, b]
        when:
        fx { surface.select(a); surface.bringToFront() }
        then: surface.shapes == [b, a]
    }

    def "grouped shapes are selected and moved together until ungrouped"() {
        given:
        def a = shape('a', 50, 50)
        def b = shape('b', 250, 50)
        shape('c', 450, 50)
        fx { surface.select(a, b); surface.groupSelection(); surface.clearSelection() }

        when: drag(100, 80, 120, 100)
        then:
        chosen == ['a', 'b']
        at(b)[0..1] == [270, 70]

        when: "a double click reaches one of them"
        click(120, 100, [count: 2])
        then: chosen == ['a']

        when:
        fx { surface.select(a, b); surface.ungroupSelection() }
        click(120, 100)
        then: chosen == ['a']

        when: undo()
        and: fx { surface.clearSelection() }
        and: click(120, 100)
        then: chosen == ['a', 'b']
    }

    def "deleting a shape takes its connectors, and undo brings back both"() {
        given:
        def a = shape('a', 50, 50)
        def b = shape('b', 250, 50)
        def line = connect(a, b)
        click(100, 80)

        when: key(KeyCode.DELETE)
        then:
        surface.shapes == [b]
        surface.connectors == []
        chosen == []

        when: undo()
        then:
        surface.shapes == [a, b]
        surface.connectors == [line]
    }

    def "actions are enabled when they would do something"() {
        given:
        def a = shape('a', 50, 50)
        def b = shape('b', 250, 50)
        expect: !surface.deleteAction.enabled && !surface.groupAction.enabled
        when: fx { surface.select(a) }
        then: surface.deleteAction.enabled && !surface.groupAction.enabled
        when: fx { surface.select(a, b) }
        then: surface.groupAction.enabled && !surface.ungroupAction.enabled
        when: key(KeyCode.G, [ctrl: true])
        then: surface.ungroupAction.enabled
    }

    // ---- staying in step with a model

    def "a model change made in onEdit is undone in the same step"() {
        given:
        def model = ['a', 'b'] as Set
        shape('a', 50, 50)
        shape('b', 250, 50)
        surface.onEdit = { edit ->
            edit.removed.each { gone ->
                surface.undoManager.execute('Delete', { model.remove(gone.id) }, { model.add(gone.id) })
            }
        }
        when:
        click(100, 80)
        key(KeyCode.DELETE)
        then:
        model == ['b'] as Set
        steps == ['Delete']
        when: undo()
        then:
        model == ['a', 'b'] as Set
        surface.shapes*.id == ['a', 'b']
        when: redo()
        then:
        model == ['b'] as Set
        surface.shapes*.id == ['b']
    }

    def "if the model refuses, the diagram goes back too"() {
        given:
        def a = shape('a', 50, 50)
        surface.onEdit = { throw new IllegalStateException('no') }
        when: fx { surface.remove([a]) }
        then:
        thrown(IllegalStateException)
        surface.shapes == [a]
        steps == []
    }

    def "several changes in edit are one step, and none of them if it fails"() {
        given: def a = shape('a', 50, 50)
        when:
        fx { surface.edit('Tidy') { a.layoutX = 10; surface.add(new DiagramShape(300, 300, 50, 50)) } }
        then:
        steps == ['Tidy']
        when: undo()
        then:
        a.layoutX == 50
        surface.shapes == [a]
        when: fx { surface.edit('Broken') { a.layoutX = 99; throw new IllegalStateException() } }
        then:
        thrown(IllegalStateException)
        a.layoutX == 50
    }

    def "undo leaves alone what has been loaded since"() {
        given:
        def a = shape('a', 50, 50)
        def b = shape('b', 250, 50)
        fx { surface.select(a); surface.bringToFront() }
        def c = shape('c', 450, 50)
        when: undo()
        then: surface.shapes == [a, b, c]
    }

    // ---- zoom, tools, layout

    def "zooming keeps the point under the pointer where it is"() {
        when: fx { surface.zoomAt(2.5, 300, 200) }
        then: near(surface.toDiagram(300, 200), 300, 200)
        when: fx { surface.zoom = 100 }
        then: surface.zoom == 4
    }

    def "editing works the same when zoomed and panned"() {
        given: def a = shape('a', 50, 50)
        fx { surface.zoomAt(2, 0, 0); surface.panBy(-60, -40); settle() }
        when: drag(100, 80, 140, 110)
        then: at(a)[0..1] == [90, 80]
    }

    def "zoom to fit shows everything"() {
        given:
        shape('a', -500, -300)
        shape('b', 1500, 900)
        when: fx { surface.zoomToFit(); settle() }
        then: surface.visibleArea.contains(surface.contentBounds)
    }

    def "a placing tool drops on the next click and is then put down"() {
        given: surface.onDrop = { drop -> new DiagramShape(0, 0, 100, 60).tap { id = drop.data } }
        when:
        fx { surface.armPlace('new') }
        click(300, 200)
        then:
        at(surface.find('new')) == [250, 170, 100, 60]
        chosen == ['new']
        steps == ['Add']
        !surface.armed
        when: undo()
        then: surface.shapes == []
    }

    def "dragging with a placing tool draws the shape to size"() {
        given: surface.onDrop = { drop -> new DiagramShape(0, 0, 100, 60).tap { id = drop.data } }
        when:
        fx { surface.armPlace('new') }
        press(400, 300)
        moveTo(200, 150)
        then: surface.overlay.rubberBand.width == 200
        when: release(200, 150)
        then:
        at(surface.find('new')) == [200, 150, 200, 150]
        steps == ['Add']
        surface.overlay.rubberBand == null
    }

    def "armedProperty says when a tool is used or put down, but not when it is swapped"() {
        given:
        def heard = []
        surface.armedProperty().addListener { a, b, now -> heard << now }
        surface.onDrop = { null }
        when: fx { surface.armPlace('one'); surface.armConnect() }
        then: heard == [true]
        when: key(KeyCode.ESCAPE)
        then: heard == [true, false]
        when:
        fx { surface.armPlace('two') }
        click(300, 200)
        then: heard == [true, false, true, false]
    }

    def "a layout survives being written as JSON, without touching another diagram"() {
        given:
        def a = shape('a', 50, 50)
        def b = shape('b', 250, 50)
        def line = connect(a, b)
        fx {
            line.addLabel('uses').offset = new javafx.geometry.Point2D(3, 14)
            line.bends = [new javafx.geometry.Point2D(200, 200)]
            surface.select(a)
            surface.bringToFront()
        }
        def saved = JsonOutput.toJson(surface.saveLayout())

        when:
        fx {
            a.relocate(500, 500)
            surface.sendToBack()
            line.bends = []
            line.labels[0].offset = null
            surface.restoreLayout(new JsonSlurper().parseText(saved) as Map)
        }
        then:
        at(a) == [50, 50, 100, 60]
        surface.shapes == [b, a]
        line.bends*.x == [200]
        line.labels[0].offset.y == 14
        JsonOutput.toJson(surface.saveLayout()) == saved
    }
}
