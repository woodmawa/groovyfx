/*
 * SPDX-License-Identifier: Apache-2.0
 */
package groovyx.javafx.diagram

import javafx.application.Platform
import javafx.event.Event
import javafx.scene.Node
import javafx.scene.Scene
import javafx.scene.input.KeyCode
import javafx.scene.input.KeyEvent
import javafx.scene.input.MouseButton
import javafx.scene.input.MouseEvent
import javafx.scene.input.PickResult
import javafx.stage.Stage
import spock.lang.Specification

import java.util.concurrent.FutureTask
import java.util.concurrent.TimeUnit

/** Drives a surface through real mouse and key events, in diagram coordinates. */
abstract class DiagramSpec extends Specification {

    DiagramSurface surface
    Stage stage
    private static boolean started

    def setup() {
        if (!started) {
            try { Platform.startup {} } catch (IllegalStateException ignored) { /* already running */ }
            Platform.implicitExit = false
            started = true
        }
        fx {
            surface = new DiagramSurface()
            stage = new Stage(scene: new Scene(surface, 800, 600))
            stage.show()
            settle()
        }
    }

    def cleanup() { fx { stage.close() } }

    static <T> T fx(Closure<T> work) {
        if (Platform.fxApplicationThread) return work.call()
        def task = new FutureTask<T>(work)
        Platform.runLater(task)
        try {
            task.get(20, TimeUnit.SECONDS)
        } catch (java.util.concurrent.ExecutionException e) {
            throw e.cause
        }
    }

    void settle() {
        surface.applyCss()
        surface.requestLayout()
        surface.layout()
    }

    DiagramShape shape(String id, double x, double y, double w = 100, double h = 60) {
        def s = new DiagramShape(x, y, w, h)
        s.id = id
        fx { surface.load(s); settle() }
        s
    }

    DiagramFrame frame(String id, double x, double y, double w, double h) {
        def f = new DiagramFrame(id, x, y, w, h)
        f.id = id
        fx { surface.load(f); settle() }
        f
    }

    DiagramConnector connect(DiagramShape a, DiagramShape b) {
        fx {
            def c = new DiagramConnector(a, b)
            c.id = "${a.id}-${b.id}"
            surface.load(c)
            settle()
            c
        }
    }

    void press(double x, double y, Map keys = [:]) { mouse(MouseEvent.MOUSE_PRESSED, x, y, keys) }
    void moveTo(double x, double y, Map keys = [:]) { mouse(MouseEvent.MOUSE_DRAGGED, x, y, keys) }
    void release(double x, double y, Map keys = [:]) { mouse(MouseEvent.MOUSE_RELEASED, x, y, keys) }

    void click(double x, double y, Map keys = [:]) { press(x, y, keys); release(x, y, keys) }

    /** Alt by default, so that snapping doesn't change where things end up. */
    void drag(double x1, double y1, double x2, double y2, Map keys = [alt: true]) {
        press(x1, y1, keys)
        moveTo((x1 + x2) / 2, (y1 + y2) / 2, keys)
        moveTo(x2, y2, keys)
        release(x2, y2, keys)
    }

    void mouse(type, double x, double y, Map keys) {
        fx {
            Node view = surface.lookup('.diagram-viewport')
            def at = surface.toView(x, y)
            def p = view.localToScreen(at.x, at.y)
            def s = view.localToScene(at.x, at.y)
            def button = keys.button ?: MouseButton.PRIMARY
            Event.fireEvent(view, new MouseEvent(type, s.x, s.y, p.x, p.y, button, (keys.count ?: 1) as int,
                    keys.shift as boolean, keys.ctrl as boolean, keys.alt as boolean, keys.ctrl as boolean && MAC,
                    button == MouseButton.PRIMARY, button == MouseButton.MIDDLE, button == MouseButton.SECONDARY,
                    false, false, true, new PickResult(view, s.x, s.y)))
            settle()
        }
    }
    static final boolean MAC = System.getProperty('os.name').startsWith('Mac')

    void key(KeyCode code, Map keys = [:], type = KeyEvent.KEY_PRESSED) {
        fx {
            Event.fireEvent(surface, new KeyEvent(type, '', '', code, keys.shift as boolean,
                    keys.ctrl as boolean && !MAC, keys.alt as boolean, keys.ctrl as boolean && MAC))
            settle()
        }
    }

    void undo() { fx { surface.undoManager.undo(); settle() } }
    void redo() { fx { surface.undoManager.redo(); settle() } }
    List<String> getSteps() { surface.undoManager.undoDescriptions }
    List getChosen() { surface.selection*.id }

    static List at(DiagramShape s) { [s.layoutX, s.layoutY, s.width, s.height] }
    static boolean near(javafx.geometry.Point2D p, double x, double y, double within = 0.6) { p.distance(x, y) <= within }
}
