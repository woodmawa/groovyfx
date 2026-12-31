package groovyx.javafx

import groovyx.javafx.components.ColorPanel
import groovyx.javafx.components.NumberField
import groovyx.javafx.test.FxTestSupport
import javafx.scene.Node
import javafx.scene.control.TextField
import javafx.scene.paint.Color
import spock.lang.Specification

class ColorPanelSpec extends Specification {

    def setupSpec() { GroovyFX.initJavaFX() }

    def setup() { onFx { ColorPanel.recent.clear() } }

    private static onFx(Closure work) { FxTestSupport.runFx(work) }

    private static Node named(ColorPanel panel, String name) {
        def find
        find = { Node node -> node.accessibleText == name ? node : node.hasProperty('children') ? node.children.findResult(find) : null }
        find(panel)
    }

    private static TextField hex(ColorPanel panel) { named(panel, 'Hex colour') as TextField }

    def "every part shows the value"() {
        when:
        def seen = onFx {
            def panel = new SceneGraphBuilder().colorPanel(value: Color.web('#4080c0'))
            [hex(panel).text, ['Red', 'Green', 'Blue'].collect { named(panel, it).value }, Math.round(named(panel, 'Hue').value)]
        }

        then:
        seen == ['#4080C0', [64d, 128d, 192d], 210]
    }

    def "typing a hex colour or a number changes the value"() {
        when:
        def seen = onFx {
            def panel = new ColorPanel()
            hex(panel).text = 'ff0000'
            def typed = panel.value
            (named(panel, 'Blue') as NumberField).text = '255'
            [typed, panel.value]
        }

        then:
        seen == [Color.RED, Color.MAGENTA]
    }

    def "text that is no colour is marked and changes nothing"() {
        when:
        def seen = onFx {
            def panel = new SceneGraphBuilder().colorPanel(value: 'red')
            hex(panel).text = '#12'
            [panel.value, hex(panel).pseudoClassStates*.pseudoClassName.contains('invalid')]
        }

        then:
        seen == [Color.RED, true]
    }

    def "opacity shows in the hex text, and can be ruled out"() {
        given:
        def halfRed = Color.color(1, 0, 0, 0.5)

        expect:
        ColorPanel.toHex(halfRed) == '#FF000080'
        onFx { new SceneGraphBuilder().colorPanel(value: halfRed, showOpacity: false) }.value == Color.RED
    }

    def "the hue survives a trip through grey"() {
        expect:
        onFx {
            def panel = new SceneGraphBuilder().colorPanel(value: Color.BLUE)
            panel.value = Color.WHITE
            Math.round(named(panel, 'Hue').value)
        } == 240
    }

    def "a chosen swatch becomes the value and is remembered, once"() {
        when:
        def seen = onFx {
            def panel = new SceneGraphBuilder().colorPanel(palette: ['red', 'lime'])
            ['#FF0000', '#00FF00', '#FF0000'].each { named(panel, it).fire() }
            [panel.value, ColorPanel.recent as List]
        }

        then:
        seen == [Color.RED, [Color.RED, Color.LIME]]
    }

    def "a colour field follows its panel"() {
        expect:
        onFx {
            def field = new SceneGraphBuilder().colorField(value: 'red')
            def before = field.text
            field.panel.value = Color.BLUE
            [before, field.text, field.value]
        } == ['#FF0000', '#0000FF', Color.BLUE]
    }
}
