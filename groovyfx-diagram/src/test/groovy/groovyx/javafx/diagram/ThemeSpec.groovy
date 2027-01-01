/*
 * SPDX-License-Identifier: Apache-2.0
 */
package groovyx.javafx.diagram

import groovy.json.JsonOutput
import groovy.json.JsonSlurper
import javafx.scene.control.Label
import javafx.scene.paint.Color
import javafx.scene.Scene

class ThemeSpec extends DiagramSpec {

    static final DiagramTheme WARM = new DiagramTheme('Warm', [step: DiagramTheme.part(fill: '#fff3b0', stroke: '#8f7d1e', bold: true), flow: DiagramTheme.part(stroke: '#8f7d1e', lineStyle: 'dashed')])

    def "a kind the theme doesn't know is drawn as the next one named, and the old look goes"() {
        given:
        def s = shape('a', 10, 10)
        fx { s.look = new DiagramLook(italic: true) }
        when: fx { WARM.apply(s, 'decision', 'step') }
        then:
        s.fill == Color.web('#fff3b0') && s.stroke == Color.web('#8f7d1e')
        s.look == new DiagramLook(bold: true)
        when: fx { WARM.apply(s, 'other') }
        then: s.fill == null && s.stroke == null && s.look.default
    }

    def "a theme comes back from JSON the same"() {
        expect: DiagramTheme.of(new JsonSlurper().parseText(JsonOutput.toJson(WARM.toMap())) as Map) == WARM
    }

    private ThemePane pane(List own = []) {
        fx {
            def a = new DiagramShape(0, 0, 100, 50, new Label('Step')), b = new DiagramShape(200, 0, 100, 50, new Label('End'))
            def p = new ThemePane([step: a, end: b, flow: new DiagramConnector(a, b)], [DiagramTheme.PLAIN, WARM], own, { it == 'end' ? ['end', 'step'] : [it] })
            stage.scene = new Scene(p, 800, 600)
            p
        }
    }

    def "samples are drawn in the chosen theme, and changing one changes the theme"() {
        given:
        def p = pane()
        def told = []
        p.onChange = { told << it.name }
        when: fx { p.value = WARM }
        then:
        p.surface.shapes*.fill == [Color.web('#fff3b0')] * 2
        told == []
        when: fx { p.surface.select(p.surface.shapes[1]); p.surface.changeLook('Italic', italic: true); p.surface.strokeSelection(Color.RED) }
        then:
        p.value.name == 'Warm (changed)'
        p.value.partFor('end').stroke == Color.RED && p.value.partFor('end').look.italic
        p.value.partFor('step') == WARM.partFor('step')
        when: 'it is undone'
        fx { p.surface.undoManager.undo(); p.surface.undoManager.undo() }
        then:
        p.value == WARM
        told == ['Warm (changed)', 'Warm (changed)', 'Warm (changed)', 'Warm']
    }

    def "the samples are shown at their own size when there is room"() {
        given: def p = pane()
        when: fx { p.applyCss(); p.layout() }
        then: p.surface.zoom == 1
    }

    def "a changed theme is saved under a name of its own, and can be deleted"() {
        given:
        def p = pane()
        def saved = []
        p.onSave = { saved << it*.name }
        p.askName = { 'Mine' }
        when:
        fx { p.surface.select(p.surface.shapes[0]); p.surface.fillSelection(Color.RED); p.lookup('#themeSaveAs').fire() }
        then:
        p.value.name == 'Mine' && p.value.partFor('step').fill == Color.RED
        when: fx { p.lookup('#themeDelete').fire() }
        then:
        saved == [['Mine'], []]
        p.value == DiagramTheme.PLAIN
    }

    def "the samples can't be deleted"() {
        given: def p = pane()
        when: fx { p.surface.selectAll(); p.surface.deleteAction.fire() }
        then: p.surface.shapes.size() == 2
    }
}
