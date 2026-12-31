package groovyx.javafx

import groovyx.javafx.appsupport.Theme
import groovyx.javafx.components.Badge
import groovyx.javafx.components.ToggleSwitch
import groovyx.javafx.test.FxTestSupport
import javafx.scene.Scene
import javafx.scene.input.KeyCode
import javafx.scene.input.KeyEvent
import javafx.scene.paint.Color
import spock.lang.Specification

class ThemeSpec extends Specification {

    def setupSpec() { GroovyFX.initJavaFX() }

    private static onFx(Closure work) { FxTestSupport.runFx(work) }

    private static Color badgeColour(Badge badge) {
        badge.scene.root.applyCss()
        badge.backgroundFill as Color
    }

    def "a scene loads the default stylesheet ahead of the script's own"() {
        when:
        Scene scene = onFx {
            new SceneGraphBuilder().scene(stylesheets: ['own.css']) { label('x') }
        }

        then:
        scene.stylesheets == [Theme.STYLESHEET, 'own.css']
    }

    def "a scene can leave the default stylesheet out"() {
        expect:
        onFx { new SceneGraphBuilder().scene(defaultStylesheet: false) { label('x') } }.stylesheets.empty
    }

    def "a scene can start dark, and an unknown theme is refused"() {
        expect:
        onFx { new SceneGraphBuilder().scene(theme: 'dark') { label('x') } }.stylesheets ==
                [Theme.STYLESHEET, Theme.DARK_STYLESHEET]

        when:
        onFx { new SceneGraphBuilder().scene(theme: 'drak') { label('x') } }

        then:
        def e = thrown(Exception)
        (e.cause ?: e).message.contains('drak')
    }

    def "components change colour with the theme"() {
        when:
        def colours = onFx {
            def sg = new SceneGraphBuilder()
            def scene = sg.scene { vbox { badge('x', id: 'b', variant: 'danger') } }
            def light = badgeColour(sg.b)
            Theme.setDark(scene, true)
            def dark = badgeColour(sg.b)
            Theme.setDark(scene, false)
            [light, dark, badgeColour(sg.b)]
        }

        then:
        colours == [Color.web('#c62828'), Color.web('#ff8a80'), Color.web('#c62828')]
    }

    def "a colour set on a badge in code is kept"() {
        expect:
        onFx {
            def sg = new SceneGraphBuilder()
            sg.scene { vbox { badge('x', id: 'b', backgroundFill: Color.PURPLE) } }
            badgeColour(sg.b)
        } == Color.PURPLE
    }

    def "a badge refuses an unknown variant"() {
        when:
        new Badge().setVariant('purple')

        then:
        thrown(IllegalArgumentException)
    }

    def "the space bar flips a toggleSwitch"() {
        given:
        def toggle = new ToggleSwitch()

        when:
        onFx {
            toggle.fireEvent(new KeyEvent(KeyEvent.KEY_PRESSED, ' ', ' ', KeyCode.SPACE, false, false, false, false))
        }

        then:
        toggle.selected
    }
}
