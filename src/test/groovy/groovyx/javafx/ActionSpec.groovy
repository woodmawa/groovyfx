package groovyx.javafx

import groovyx.javafx.appsupport.Action
import groovyx.javafx.components.Icon
import groovyx.javafx.components.action.ActionRegistry
import groovyx.javafx.test.FxTestSupport
import javafx.scene.Scene
import javafx.scene.input.KeyCode
import javafx.scene.input.KeyCombination
import javafx.scene.input.KeyEvent
import javafx.scene.layout.Pane
import spock.lang.Specification

class ActionSpec extends Specification {

    def setupSpec() { GroovyFX.initJavaFX() }

    private static onFx(Closure work) { FxTestSupport.runFx(work) }

    private static void press(Scene scene, KeyCode code) {
        scene.root.fireEvent(new KeyEvent(KeyEvent.KEY_PRESSED, '', '', code, false, true, false, false))
    }

    def "one fxaction drives a button, an icon button and a menu item"() {
        given:
        def runs = 0
        def sg = new SceneGraphBuilder()

        when:
        def seen = onFx {
            sg.actions {
                fxaction(id: 'saveIt', name: 'Save', icon: 'save', accelerator: 'Ctrl+S', onAction: { runs++ })
            }
            def controls = [sg.button(sg.saveIt), sg.iconButton(sg.saveIt), sg.menuItem(sg.saveIt)]
            controls*.fire()
            sg.saveIt.name = 'Save now'
            sg.saveIt.enabled = false
            [controls*.text, controls*.disable, controls*.graphic*.getClass(), controls[2].accelerator]
        }

        then:
        runs == 3
        sg.saveIt.id == 'saveIt'
        seen[0] == ['Save now'] * 3
        seen[1] == [true] * 3
        seen[2] == [Icon] * 3
        seen[3] == KeyCombination.valueOf('Ctrl+S')
    }

    def "a toggle and a check menu item that share an action stay in step"() {
        when:
        def seen = onFx {
            def action = new Action(name: 'Grid')
            def sg = new SceneGraphBuilder()
            def toggle = sg.iconToggleButton(action)
            def item = sg.checkMenuItem(action)
            toggle.fire()
            def afterClick = [action.selected, item.selected]
            item.selected = false
            [afterClick, action.selected, toggle.selected]
        }

        then:
        seen == [[true, true], false, false]
    }

    def "an icon button lets go of its old action"() {
        when:
        def seen = onFx {
            def first = new Action(name: 'First', onAction: {})
            def button = new groovyx.javafx.components.IconButton(action: first)
            button.action = new Action(name: 'Second', enabled: true)
            first.enabled = false
            button.disable
        }

        then:
        !seen
    }

    def "a disabled action does not run"() {
        given:
        def runs = 0
        def action = new Action(onAction: { runs++ }, enabled: false)

        when:
        action.fire()

        then:
        runs == 0
    }

    def "registered actions answer to their accelerator, unless disabled"() {
        given:
        def runs = []
        def registry = new ActionRegistry()
        def save = new Action(id: 'save', accelerator: KeyCombination.valueOf('Ctrl+S'), onAction: { runs << 'save' })
        def open = new Action(id: 'open', accelerator: KeyCombination.valueOf('Ctrl+O'), onAction: { runs << 'open' })
        [save, open].each { registry.register(it) }

        when:
        onFx {
            def scene = new Scene(new Pane())
            registry.install(scene)
            open.enabled = false
            press(scene, KeyCode.S)
            press(scene, KeyCode.O)
            save.accelerator = KeyCombination.valueOf('Ctrl+D')
            press(scene, KeyCode.S)
            press(scene, KeyCode.D)
            registry.unregister('save')
            press(scene, KeyCode.D)
        }

        then:
        runs == ['save', 'save']
        registry.get('open').is(open)
        registry.get('save') == null
    }

    def "the older action class works with every control"() {
        given:
        def runs = 0
        def old = new groovyx.javafx.components.action.Action(id: 'x', text: 'Old', handler: { runs++ })

        when:
        def button = onFx { new SceneGraphBuilder().button(old).tap { fire() } }

        then:
        runs == 1
        button.text == 'Old'
    }

    def "shortcut takes an action in the DSL"() {
        given:
        def action = new Action(accelerator: KeyCombination.valueOf('F5'))

        expect:
        onFx { new SceneGraphBuilder().keyboardShortcutRegistry { shortcut(action) } }.actions == [action]
    }

    def "a ribbon takes its file menu and quick access bar from the DSL"() {
        given:
        def open = new Action(name: 'Open')

        when:
        def ribbon = onFx {
            new SceneGraphBuilder().ribbon {
                backstage('Main') { menuItem(open) }
                quickAccess { button('Q') }
                ribbonTab('Home') { ribbonGroup('Edit') { button('Cut') } }
            }
        }

        then:
        ribbon.backstage.text == 'Main'
        ribbon.backstage.items*.text == ['Open']
        ribbon.quickAccess.items*.text == ['Q']
    }
}
