/*
 * SPDX-License-Identifier: Apache-2.0
 */
package groovyx.javafx.diagram

import groovy.json.JsonOutput
import groovy.json.JsonSlurper
import javafx.scene.Scene
import javafx.scene.control.Label
import javafx.scene.paint.Color
import javafx.scene.paint.LinearGradient
import javafx.stage.Stage

class LookSpec extends DiagramSpec {

    static final Color RED = Color.web('#d93025'), BLUE = Color.web('#2b6cc4')

    DiagramShape box
    Label words

    def setup() {
        words = new Label('Words')
        box = new DiagramShape(50, 50, 120, 80, words)
        box.id = 'box'
        fx { surface.load(box); surface.select(box); settle() }
    }

    def "lettering, line and corners are drawn, and undone in one step each"() {
        when:
        fx {
            surface.changeLook('Lettering', fontFamily: 'Monospaced', fontSize: 20, bold: true, italic: true, textColour: RED)
            surface.changeLook('Border', lineWidth: 4, lineStyle: 'dashed', corner: 12)
            settle()
        }
        then:
        words.font.size > 25 && words.font.style.toLowerCase().contains('bold')
        words.textFill == RED
        box.border.strokes[0].widths.top == 4
        box.border.strokes[0].topStyle.dashArray.size() == 2
        box.border.strokes[0].radii.topLeftHorizontalRadius == 12
        box.background.fills[0].radii.topLeftHorizontalRadius == 12
        and: "the outline doesn't turn red with the words"
        box.border.strokes[0].topStroke != RED
        steps == ['Border', 'Lettering']
        when: undo(); undo(); fx { settle() }
        then:
        box.look.default
        box.border.strokes[0].widths.top == 1 && words.textFill != RED
    }

    def "a connector takes line, style and lettering, and goes back to its own dashes"() {
        given:
        def line = connect(box, shape('b', 400, 50))
        fx { line.dashed = true; line.addLabel('hello'); surface.select(line) }
        when: fx { surface.changeLook('x', lineWidth: 3, lineStyle: DiagramLook.LineStyle.SOLID, textColour: RED, fontSize: 18); settle() }
        then:
        line.lookup('.diagram-connector-line').strokeWidth == 3
        line.lookup('.diagram-connector-line').strokeDashArray.empty
        line.labels[0].textFill == RED
        line.dashed
        when: undo()
        then: line.lookup('.diagram-connector-line').strokeDashArray as List == [7d, 4d]
    }

    def "a note draws its own line"() {
        given: def note = new DiagramNote('n', 300, 0, 100, 60)
        when: fx { surface.load(note); surface.select(note); surface.changeLook('x', lineWidth: 3, lineStyle: 'dotted', corner: 10); settle() }
        then:
        note.lookup('.diagram-note-paper').strokeWidth == 3
        note.lookup('.diagram-note-paper').strokeDashArray.size() == 2
        !note.hasCorners() && note.covers(301, 59, 0)
    }

    def "a fill can fade and be seen through"() {
        when: fx { DiagramLooks.fade(surface, BLUE, Color.WHITE, true, 0.25); settle() }
        def paint = box.background.fills[0].fill
        then:
        paint instanceof LinearGradient
        paint.stops[0].color.opacity == 0.75d && paint.endX == 1
        when: fx { DiagramLooks.fade(surface, null, null, false, 0.25); settle() }
        then: box.background.fills[0].fill instanceof Color && box.look.default
    }

    def "transparency keeps the colour the shape has, its own or the stylesheet's"() {
        given: def was = box.shownColour
        when: fx { DiagramLooks.transparency(surface, 0.4) }
        then:
        Math.abs(box.fill.opacity - 0.6) < 0.001
        Math.abs(box.fill.red - was.red) < 0.01
        when: "another colour is picked, with the line to match"
        fx { DiagramLooks.fill(surface, BLUE, true) }
        then:
        Math.abs(box.fill.opacity - 0.6) < 0.001 && box.stroke == DiagramLooks.lineFor(BLUE)
        steps[0] == 'Fill colour'
    }

    def "round corners aren't part of the shape"() {
        expect: box.covers(51, 51, 0)
        when: fx { box.look = new DiagramLook(corner: 26) }
        then: !box.covers(51, 51, 0) && box.covers(60, 60, 0) && box.covers(51, 90, 0)
    }

    def "looks and options are saved, and only when there are any"() {
        given:
        def plain = shape('plain', 300, 0)
        fx { surface.changeLook('x', bold: true, lineStyle: 'dotted', textColour: RED, corner: 8); surface.changeOptions('y', parent: 'name', gone: null) }
        def saved = fx { JsonOutput.toJson(surface.saveLayout()) }
        when:
        def was = box.look
        fx { box.look = null; box.options = null; plain.look = new DiagramLook(bold: true); surface.restoreLayout(new JsonSlurper().parseText(saved)) }
        then:
        box.look == was && box.options == [parent: 'name']
        plain.look.default
        !new JsonSlurper().parseText(saved).shapes.find { it.id == 'plain' }.keySet().any { it in ['look', 'options'] }
    }

    def "an option is undone like anything else"() {
        when: fx { surface.changeOptions('Show', titles: true) }
        then: box.options == [titles: true]
        when: undo()
        then: box.options == [:]
    }

    def "a look refuses what it doesn't have"() {
        when: new DiagramLook(colour: 'red')
        then: thrown(IllegalArgumentException)
    }

    def "the pane shows the selection and changes it"() {
        given:
        def other = shape('other', 300, 0)
        def (pane, window) = fx {
            def p = new LookPane(surface)
            def w = new Stage(scene: new Scene(p, 900, 200))
            w.show()
            [p, w]
        }
        when:
        fx {
            pane.lookup('#lookBold').fire()
            pane.lookup('#lookWidth').items.find { it.text == '3' }.fire()
            pane.lookup('#lookTransparency').value = 50
        }
        then:
        box.look == new DiagramLook(bold: true, lineWidth: 3)
        box.fill.opacity == 0.5d
        steps == ['Transparency', 'Line width', 'Bold']
        when: "another shape is given the same appearance"
        fx {
            surface.select(other)
            def list = pane.lookup('#lookExisting')
            list.onShowing.handle(null)
            list.value = list.items.find { it.name == 'Like box' }
            pane.lookup('#lookApply').fire()
        }
        then:
        other.look == box.look && other.fill == box.fill
        when: undo()
        then: other.look.default && fx { !pane.lookup('#lookBold').selected }
        when: fx { surface.clearSelection() }
        then: pane.disabled
        cleanup: fx { window.close() }
    }

    def "what marks the selection has its colours in the very first frame"() {
        given:
        def s = shape('a', 100, 100)
        when: "it is drawn while laying out, when the styles of the frame are already done"
        def marks = fx {
            surface.select([s])
            surface.requestLayout()
            surface.layout()
            surface.lookupAll('.diagram-selection').toList() + surface.lookupAll('.diagram-handle').toList()
        }
        then:
        marks.size() > 4
        marks.every { it.fill != javafx.scene.paint.Color.BLACK }
    }
}
