/*
 * SPDX-License-Identifier: Apache-2.0
 */
package groovyx.javafx.diagram

import javafx.scene.shape.LineTo
import javafx.scene.shape.Path

class NoteSpec extends DiagramSpec {

    DiagramNote note

    def setup() {
        note = new DiagramNote('Remember the milk', 200, 100, 160, 80)
        fx { surface.load(note); settle() }
    }

    private double fold() {
        LineTo inner = (note.lookup('.diagram-note-flap') as Path).elements[1]
        note.width - 0.5 - inner.x
    }

    def "the fold keeps its size when the note is resized"() {
        expect: fold() == DiagramNote.FOLD
        when: fx { note.geometry = new ShapeGeometry(200, 100, 400, 300); settle() }
        then: fold() == DiagramNote.FOLD
        and: "the outline goes round the new size"
        (note.lookup('.diagram-note-paper') as Path).boundsInParent.width >= 399
    }

    def "the cut corner isn't part of the note"() {
        expect:
        note.covers(x, y, 0) == inside
        where:
        x     | y     || inside
        358   | 102   || false
        346.5 | 101   || true
        352   | 108   || true
        359   | 115   || true
        201   | 101   || true
    }

    def "a connector stops at the fold"() {
        given: "a shape up and to the right, in line with the corner"
        def far = shape('far', 420, -40, 40, 40)
        def line = new DiagramConnector(far, note)
        when:
        fx { surface.load(line); line.targetAnchor = null; settle() }
        def end = line.points[-1]
        then:
        !note.covers(end.x + 1, end.y - 1, 0)
        note.covers(end.x - 1, end.y + 1, 0)
        when: "aimed straight at the corner"
        fx { far.relocate(note.layoutX + 160 + 60 - 20, note.layoutY - 30 - 20); settle() }
        def corner = line.points[-1]
        then: corner.distance(360, 100) > 5
    }

    def "text wraps, keeps clear of the flap, and the note grows with it"() {
        given: def label = note.lookup('.diagram-note-text')
        expect: label.boundsInParent.maxX <= note.width - DiagramNote.FOLD
        when:
        def before = fx { note.geometry = new ShapeGeometry(200, 100, 160, -1); settle(); note.height }
        def after = fx { note.text = 'Remember the milk, the bread, the butter, and something for the cat'; note.autosize(); settle(); note.height }
        then: after > before
    }
}
