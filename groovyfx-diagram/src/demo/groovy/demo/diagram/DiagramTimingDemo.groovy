package demo.diagram

import groovyx.javafx.GroovyFX
import groovyx.javafx.diagram.DiagramConnector
import groovyx.javafx.diagram.DiagramShape
import groovyx.javafx.diagram.DiagramSurface
import javafx.animation.AnimationTimer
import javafx.event.Event
import javafx.scene.control.Label
import javafx.scene.input.MouseButton
import javafx.scene.input.MouseEvent

/**
 * Times a diagram of 500 shapes and 600 connectors, and prints the results.
 * One frame on a 60 Hz screen is 16.7 ms.
 */
GroovyFX.start {
    def surface = new DiagramSurface(showGrid: true)
    def shapes = (0..<500).collect { int i ->
        new DiagramShape((i % 25) * 150, i.intdiv(25) * 110, 110, 60, new Label("Shape ${i + 1}"))
    }
    def lines = (0..<600).collect { int i -> new DiagramConnector(shapes[i % 500], shapes[(i * 7 + 26) % 500]) }

    stage(title: 'Diagram timing', width: 1200, height: 800, visible: true) { scene(root: surface) }

    def results = [:]
    def time = { String what, int times, Closure work ->
        5.times(work)
        def start = System.nanoTime()
        times.times(work)
        results[what] = (System.nanoTime() - start) / times / 1_000_000d
    }
    def settle = { surface.layout() }

    def start = System.nanoTime()
    surface.load(shapes + lines)
    surface.applyCss()
    settle()
    results['Open (once)'] = (System.nanoTime() - start) / 1_000_000d
    surface.zoomToFit()
    settle()

    def view = surface.lookup('.diagram-viewport')
    def mouse = { type, double x, double y ->
        def p = surface.toView(x, y)
        Event.fireEvent(view, new MouseEvent(type, p.x, p.y, p.x, p.y, MouseButton.PRIMARY, 1,
                false, false, false, false, true, false, false, false, false, true, null))
        settle()
    }
    time('Find what is under the pointer', 200) { int i -> surface.shapeAt(3700, i * 10) ?: surface.connectorAt(3700, i * 10) }
    mouse(MouseEvent.MOUSE_PRESSED, 1550, 1130)
    time('Drag one shape, per mouse move', 100) { int i -> mouse(MouseEvent.MOUSE_DRAGGED, 1600 + i * 3, 1180 + i) }
    mouse(MouseEvent.MOUSE_RELEASED, 1900, 1280)
    surface.selectAll()
    mouse(MouseEvent.MOUSE_PRESSED, 50, 30)
    time('Drag all 500, per mouse move', 50) { int i -> mouse(MouseEvent.MOUSE_DRAGGED, 100 + i * 3, 90 + i) }
    mouse(MouseEvent.MOUSE_RELEASED, 250, 140)
    time('Undo and redo that', 20) { surface.undoManager.undo(); settle(); surface.undoManager.redo(); settle() }
    surface.clearSelection()

    // Real frames, while the view pans and zooms
    long first = 0
    int frames = 0
    new AnimationTimer() {
        void handle(long now) {
            if (!first) first = now
            frames++
            surface.zoomAt(0.3 + 0.2 * Math.sin(frames / 20d), 600, 400)
            if (now - first < 4_000_000_000L) return
            stop()
            results['Frame while zooming'] = (now - first) / 1_000_000d / (frames - 1)
            results.each { what, ms -> println "TIMING ${what.padRight(34)} ${String.format('%8.2f', ms)} ms" }
            javafx.application.Platform.exit()
        }
    }.start()
}
