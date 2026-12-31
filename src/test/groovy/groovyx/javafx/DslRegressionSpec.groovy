package groovyx.javafx

import groovyx.javafx.components.CurrencyField
import groovyx.javafx.components.PaletteView
import groovyx.javafx.components.palette.PaletteGroup
import groovyx.javafx.components.palette.PaletteItem
import groovyx.javafx.components.palette.PaletteModel
import javafx.application.Platform
import javafx.scene.Group
import javafx.scene.control.ChoiceBox
import javafx.scene.control.ScrollPane
import javafx.scene.control.TreeView
import javafx.scene.layout.VBox
import javafx.scene.paint.Color
import javafx.scene.shape.Circle
import javafx.scene.shape.Rectangle
import javafx.scene.transform.Scale
import javafx.scene.web.WebView
import javafx.stage.Stage
import spock.lang.Specification

import java.util.concurrent.FutureTask
import java.util.concurrent.TimeUnit

/** DSL behaviour the demos rely on. */
class DslRegressionSpec extends Specification {

    private static <T> T onFx(Closure<T> work) {
        def task = new FutureTask<T>(work)
        Platform.runLater(task)
        return task.get(10, TimeUnit.SECONDS)
    }

    def "build passes the primary stage to a closure that declares a parameter"() {
        when:
        def result = onFx {
            def stage = new Stage()
            def seen = null
            new SceneGraphBuilder(stage).build { primary -> seen = primary }
            [stage, seen]
        }

        then:
        result[1] != null
        result[1].is(result[0])
    }

    def "onSelect runs only when the selection changes, with the control and the item"() {
        given:
        def calls = [].asSynchronized()

        when:
        ChoiceBox box = onFx {
            new SceneGraphBuilder().choiceBox(items: ['blue', 'green']) {
                onSelect { control, item -> calls << [control, item] }
            }
        }

        then:
        calls.isEmpty()

        when:
        onFx { box.selectionModel.select('green') }
        onFx { null } // the callback is deferred: let the FX queue drain
        onFx { null }

        then:
        calls == [[box, 'green']]
    }

    def "node accepts attributes and nested content for an existing node"() {
        given:
        def rect = new Rectangle(10, 10)

        when:
        def group = onFx {
            new SceneGraphBuilder().group {
                node(rect, layoutX: 7) {
                    scale(x: 5, y: 5)
                }
            }
        }

        then:
        group.children as List == [rect]
        rect.layoutX == 7
        rect.transforms.size() == 1
        rect.transforms[0] instanceof Scale
    }

    def "nodes nested in a scene with an explicit root are added to that root"() {
        when:
        def result = onFx {
            def root = new Group()
            def scene = new SceneGraphBuilder().scene(root: root) {
                circle(radius: 5)
                vbox { label('one') }
                rectangle(width: 5, height: 5)
            }
            [root, scene]
        }

        then:
        result[1].root.is(result[0])
        result[0].children*.class == [Circle, VBox, Rectangle]
    }

    def "canvas operations draw with named and positional parameters"() {
        when:
        def pixels = onFx {
            def canvas = new SceneGraphBuilder().canvas(width: 40, height: 20) {
                fill(Color.RED)
                fillRect(x: 0, y: 0, w: 20, h: 20)
                fill(Color.BLUE)
                fillRect(20, 0, 20, 20)
            }
            def image = canvas.snapshot(null, null)
            [image.pixelReader.getColor(10, 10), image.pixelReader.getColor(30, 10)]
        }

        then:
        pixels == [Color.RED, Color.BLUE]
    }

    def "the JavaScript bridge classes that WebView and HTMLEditor need are on the classpath"() {
        // Without them WebKit crashes the JVM, so check for the class before using it.
        when:
        Class.forName('netscape.javascript.JSObject')

        then:
        noExceptionThrown()

        when:
        def title = onFx {
            def view = new WebView()
            view.engine.executeScript('window').getMember('document').getClass().name
        }

        then:
        title
    }

    static class Pen {
        Color colour = Color.RED
    }

    def "a canvas operation bound to a property uses the current value on each draw"() {
        given:
        def pen = new Pen()

        when:
        def pixels = onFx {
            def canvas = new SceneGraphBuilder().canvas(width: 20, height: 20) {
                fill(p: bind(pen, 'colour'))
                fillRect(x: 0, y: 0, w: 20, h: 20)
            }
            def pixel = { canvas.snapshot(null, null).pixelReader.getColor(10, 10) }
            def before = pixel()
            pen.colour = Color.BLUE
            canvas.userData.draw()
            [before, pixel()]
        }

        then:
        pixels == [Color.RED, Color.BLUE]
    }

    def "CurrencyField shows the raw number while it has the focus"() {
        given:
        def field = new CurrencyField(locale: Locale.UK)
        field.typedValue = 1234.50

        when:
        onFx { field.setFocused(true); field.setFocused(false) }

        then:
        field.text == '\u00a31,234.50'

        when:
        onFx { field.setFocused(true) }

        then:
        field.text == '1234.50'
    }

    def "PaletteView shows the strategy chosen after construction"() {
        given:
        def model = new PaletteModel(groups: [
                new PaletteGroup(label: 'Shapes', items: [new PaletteItem(id: 'r', label: 'Rectangle')])])

        when:
        PaletteView view = onFx {
            def v = new PaletteView()
            v.model = model
            v.renderStrategy = PaletteView.RenderStrategy.TITLED_PANE
            v
        }

        then:
        view.center instanceof ScrollPane
        view.left == null
        view.top == null
        ((ScrollPane) view.center).content.children*.text == ['Shapes']

        when:
        onFx { view.renderStrategy = PaletteView.RenderStrategy.TREE_VIEW }

        then:
        view.center instanceof TreeView
        view.left != null
        ((TreeView) view.center).root.children.size() == 1
    }
}
