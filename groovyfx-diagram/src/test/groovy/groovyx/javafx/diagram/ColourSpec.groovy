/*
 * SPDX-License-Identifier: Apache-2.0
 */
package groovyx.javafx.diagram

import groovy.json.JsonOutput
import groovy.json.JsonSlurper
import groovyx.javafx.SceneGraphBuilder
import groovyx.javafx.components.ColorSelector
import javafx.scene.Parent
import javafx.scene.control.Button
import javafx.scene.control.Label
import javafx.scene.control.Menu
import javafx.scene.paint.Color

class ColourSpec extends DiagramSpec {

    static final Color BLUE = Color.web('#cfe2ff'), RED = Color.web('#d93025')

    /** The outline and the inside. */
    static painted(DiagramShape s) { [s.border.strokes[0].topStroke, s.background.fills[0].fill] }

    static pick(Menu menu, String name) {
        def all = []
        def walk
        walk = { n -> all << n; if (n instanceof Parent) n.childrenUnmodifiable.each(walk) }
        walk(menu.items[0].content)
        all.find { it instanceof Button && (it.text == name || it.accessibleText == name) }.fire()
    }

    def "a fill colours everything selected, as one step"() {
        given:
        def a = shape('a', 0, 0)
        def note = new DiagramNote('hello', 200, 0, 120, 60)
        def other = shape('other', 400, 0)
        fx { surface.load(note); surface.select(a, note); settle() }
        when: fx { surface.fillSelection(BLUE); settle() }
        then:
        painted(a)[1] == BLUE
        note.lookup('.diagram-note-paper').fill == BLUE
        other.fill == null
        steps == ['Fill colour']
        when: undo()
        then:
        a.fill == null && note.fill == null
        painted(a)[1] != BLUE
        when: redo()
        then: painted(a)[1] == BLUE
    }

    def "a line colour goes to the selected shapes and connectors, and shows while they are selected"() {
        given:
        def a = shape('a', 0, 0)
        def line = connect(a, shape('b', 300, 0))
        def edits = []
        surface.onEdit = { edits << it }
        fx { line.targetMark = DiagramConnector.Mark.FILLED_TRIANGLE; surface.select(a, line) }
        when: fx { surface.strokeSelection(RED); settle() }
        then:
        painted(a)[0] == RED
        line.lookup('.diagram-connector-line').stroke == RED
        line.lookup('.filled').fill == RED
        steps == ['Line colour']
        edits[0].changed as Set == [a, line] as Set
        when: undo()
        then: line.stroke == null && a.stroke == null
    }

    def "a filled frame is only tinted, so that what is under it shows"() {
        given: def f = frame('f', 0, 0, 300, 200)
        when: fx { f.fill = BLUE; settle() }
        then: painted(f)[1].opacity < 0.5
    }

    def "text stays readable on its fill, and the application's own style is kept"() {
        given:
        def label = new Label('x')
        def s = new DiagramShape(0, 0, 100, 50, label)
        s.style = '-fx-opacity: 0.9'
        fx { surface.load(s); s.fill = Color.web('#102040'); settle() }
        expect: label.textFill == Color.WHITE && s.opacity == 0.9d
        when: fx { s.fill = BLUE; settle() }
        then: label.textFill.brightness < 0.3
        when: fx { s.fill = null }
        then: s.style == '-fx-opacity: 0.9'
    }

    def "colours are saved with the layout, and can be given to the builder"() {
        given:
        def made = fx {
            new SceneGraphBuilder().build {
                diagramSurface {
                    diagramShape(id: 'a', x: 0, y: 0, fill: '#cfe2ff', stroke: '#d93025')
                    diagramShape(id: 'b', x: 200, y: 0)
                    diagramConnector(id: 'c', from: 'a', to: 'b', stroke: '#d93025')
                }
            }
        }
        def saved = JsonOutput.toJson(made.saveLayout())
        when:
        fx { made.selectAll(); made.fillSelection(null); made.strokeSelection(null); made.restoreLayout(new JsonSlurper().parseText(saved)) }
        then:
        made.find('a').fill == BLUE && made.find('a').stroke == RED && made.find('c').stroke == RED
        made.find('b').fill == null
    }

    def "the colour menus are disabled until there is something they can colour"() {
        given:
        def a = shape('a', 0, 0)
        def line = connect(a, shape('b', 300, 0))
        def (fill, stroke) = fx { [DiagramMenus.fillMenu(surface), DiagramMenus.lineMenu(surface)] }
        expect: fill.disable && stroke.disable
        when: fx { surface.select(line) }
        then: fill.disable && !stroke.disable
        when:
        fx { surface.select(a); pick(fill, 'Blue') }
        then: !fill.disable && a.fill == ColorSelector.STANDARD.Blue
        when: fx { pick(fill, 'Default') }
        then: a.fill == null
    }
}
