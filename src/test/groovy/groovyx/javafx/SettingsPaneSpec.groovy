/*
 * SPDX-License-Identifier: Apache-2.0
 */
package groovyx.javafx

import groovyx.javafx.components.SettingsPane
import groovyx.javafx.test.FxTestSupport
import javafx.css.PseudoClass
import javafx.scene.Scene
import javafx.scene.control.ButtonType
import javafx.stage.Stage
import spock.lang.Specification

class SettingsPaneSpec extends Specification {

    Stage stage
    SettingsPane pane
    List handed = []

    def setupSpec() { GroovyFX.initJavaFX() }

    def setup() {
        onFx {
            pane = new SceneGraphBuilder().settingsPane(scopes: [document: 'This document', fresh: 'New documents', computer: 'This computer'],
                    defaults: [grid: false, icons: 'small', family: null, size: null, ask: true],
                    onApply: { String scope, Map values -> handed << [scope, values] })
            pane.page('Drawing', scopes: ['document', 'fresh']) {
                heading('Help')
                check('grid', 'Show a grid')
                choice('icons', 'Size of icons', [small: 'Small', large: 'Large'])
                font('family', 'size', 'Lettering')
            }
            pane.page('Deleting', scopes: ['computer']) { check('ask', 'Ask first') }
            pane.setValues([grid: true], 'document')
            pane.setValues([:], 'fresh')
            pane.setValues([:], 'computer')
            stage = new Stage(scene: new Scene(pane, 700, 500))
            stage.show()
            pane.applyCss()
            pane.layout()
        }
    }

    def cleanup() { onFx { stage.close() } }

    private static onFx(Closure work) { FxTestSupport.runFx(work) }
    private at(String css) { pane.lookup(css) }

    def "nothing is handed over until it is applied, and then only for the place that changed"() {
        when:
        def box = onFx { at('#setting-grid') }
        onFx { box.fire(); at('#setting-icons').value = 'Large' }
        then:
        pane.changed
        handed == []
        when: onFx { pane.apply() }
        then:
        handed == [['document', [grid: false, icons: 'large', family: null, size: null, ask: true]]]
        !pane.changed
        when: onFx { pane.apply() }
        then: handed.size() == 1
    }

    def "one node of the application's own can show several settings"() {
        given:
        def seen = null
        def box = new javafx.scene.layout.VBox()
        when:
        def page = onFx { pane.page('More', scopes: ['fresh']) { custom(['size', 'ask'], box, 'odd things') { seen = it } } }
        then: seen == [size: null, ask: true]
        when: onFx { page.put('size', 9); page.restoreDefaults() }
        then:
        seen == [size: null, ask: true]
        !pane.changed
        when: onFx { pane.searchText = 'odd' }
        then: pane.shownPages == ['More']
    }

    def "each place has its own values, and setting one back is no change"() {
        when:
        def seen = onFx {
            def first = at('#setting-grid').selected
            at('#settings-scope-fresh').fire()
            def second = at('#setting-grid').selected
            at('#setting-grid').fire()
            [first, second, pane.getValues('document').grid, pane.getValues('fresh').grid, pane.changed]
        }
        then: seen == [true, false, true, true, true]
        when: onFx { at('#setting-grid').fire() }
        then: !pane.changed
    }

    def "defaults are restored for the page and place being looked at"() {
        when:
        onFx {
            at('#setting-size').value = '12'
            pane.lookupAll('.button').find { it.text == 'Restore defaults' }.fire()
        }
        then:
        pane.getValues('document') == [grid: false, icons: 'small', family: null, size: null, ask: true]
        pane.changed
        onFx { at('#setting-size').value } == 'Default'
    }

    def "the search finds settings by their words, in any page"() {
        when: onFx { pane.searchText = words }
        then: pane.shownPages == pages
        when:
        onFx { pane.searchText = '' }
        then:
        pane.shownPages == ['Drawing', 'Deleting']
        where:
        words       || pages
        'GRID'      || ['Drawing']
        'large ico' || ['Drawing']
        'ask'       || ['Deleting']
        'deleting'  || ['Deleting']
        'giraffe'   || ['Nothing found']
    }

    def "what was found is marked"() {
        given: def found = PseudoClass.getPseudoClass('found')
        when: onFx { pane.searchText = 'grid' }
        then:
        onFx { at('#setting-grid').pseudoClassStates.contains(found) }
        !onFx { at('#setting-icons').parent.pseudoClassStates.contains(found) }
    }

    def "the dialog's Apply button stays open and follows the changes"() {
        when:
        def seen = onFx {
            stage.scene.root = new javafx.scene.layout.Pane()
            def d = pane.dialog(title: 'Settings')
            d.show()
            def apply = d.dialogPane.lookupButton(ButtonType.APPLY)
            def before = apply.disabled
            d.dialogPane.lookup('#setting-grid').fire()
            def during = apply.disabled
            apply.fire()
            def result = [before, during, apply.disabled, d.showing, handed.size()]
            d.dialogPane.lookup('#setting-grid').fire()
            d.dialogPane.lookupButton(ButtonType.CANCEL).fire()
            result + [d.showing, handed.size()]
        }
        then: seen == [true, false, true, true, 1, false, 1]
    }
}
