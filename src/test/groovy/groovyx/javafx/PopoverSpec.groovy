package groovyx.javafx

import groovyx.javafx.components.Popover
import groovyx.javafx.test.FxTestSupport
import spock.lang.Specification

class PopoverSpec extends Specification {

    def setupSpec() { GroovyFX.initJavaFX() }

    private static onFx(Closure work) { FxTestSupport.runFx(work) }

    def "a popover inside a button opens and closes with it"() {
        when:
        def seen = onFx {
            def sg = new SceneGraphBuilder()
            def stage = sg.stage(width: 300, height: 200) {
                scene { button('Filter', id: 'filter') { popover(id: 'pop', title: 'Filter by') { checkBox('Open only') } } }
            }
            stage.show()
            sg.filter.fire()
            def opened = sg.pop.showing
            sg.filter.fire()
            def result = [opened, sg.pop.showing, sg.pop.panel.children*.text]
            stage.hide()
            result
        }

        then:
        seen == [true, false, ['Filter by', 'Open only']]
    }

    def "it opens on the side asked for"() {
        when:
        def seen = onFx {
            def sg = new SceneGraphBuilder()
            def stage = sg.stage(x: 400, y: 300, width: 300, height: 200) {
                scene { vbox { label('Here', id: 'here') } }
            }
            stage.show()
            def at = sg.here.localToScreen(sg.here.layoutBounds)
            def result = ['bottom', 'top', 'left', 'right'].collectEntries { side ->
                def pop = sg.popover(position: side, anchor: sg.here) { label('Text') }
                pop.open()
                def spot = [pop.anchorX, pop.anchorY, pop.panel.width, pop.panel.height]
                pop.hide()
                [side, spot]
            }
            stage.hide()
            result + [at: at]
        }

        then:
        seen.bottom[1] >= seen.at.maxY
        seen.top[1] + seen.top[3] <= seen.at.minY
        seen.left[0] + seen.left[2] <= seen.at.minX
        seen.right[0] >= seen.at.maxX
    }

    def "an unknown side is refused"() {
        when:
        new Popover().position = 'middle'

        then:
        thrown(IllegalArgumentException)
    }
}
