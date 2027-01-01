package demo.diagram

import groovyx.javafx.GroovyFX
import groovyx.javafx.SceneGraphBuilder
import groovyx.javafx.appsupport.Theme
import groovyx.javafx.components.palette.PaletteGroup
import groovyx.javafx.components.palette.PaletteItem
import groovyx.javafx.components.palette.PaletteModel
import groovyx.javafx.diagram.DiagramConnector
import groovyx.javafx.diagram.DiagramFrame
import groovyx.javafx.diagram.DiagramShape
import javafx.scene.control.Label
import javafx.scene.control.Tooltip

import static groovyx.javafx.diagram.DiagramConnector.Mark
import static groovyx.javafx.diagram.DiagramConnector.Routing

/**
 * Drag things in from the palette, connect, line up, group, stack and undo.
 *
 * To try the frame: pick Line, then drag from Basket to Stock, which is underneath the alt frame.
 * Or drop a colour on Stock.
 */
GroovyFX.start {
    SceneGraphBuilder sgb = delegate as SceneGraphBuilder
    sgb.with {
        def colours = [amber: '#ffe2a8', green: '#cdebc8', blue: '#cfe2ff']

        def tools = new PaletteModel(groups: [
            new PaletteGroup(label: 'Shapes', items: [
                new PaletteItem(id: 'box', label: 'Box', icon: 'box', tooltip: 'Drag onto the diagram, or click and then click the diagram', items: [
                    new PaletteItem(id: 'oval', label: 'Oval', icon: 'ellipse'),
                    new PaletteItem(id: 'note', label: 'Note', icon: 'note')]),
                new PaletteItem(id: 'frame', label: 'Frame', icon: 'frame')]),
            new PaletteGroup(label: 'Lines', items: [
                new PaletteItem(id: 'line', label: 'Line', icon: 'line', items: [
                    new PaletteItem(id: 'arrow', label: 'Arrow', icon: 'arrow'),
                    new PaletteItem(id: 'elbow', label: 'Right-angled', icon: 'elbow'),
                    new PaletteItem(id: 'owns', label: 'Diamond', icon: 'line')])]),
            new PaletteGroup(label: 'Colours', items: colours.keySet().collect {
                new PaletteItem(id: it, label: it.capitalize(), tooltip: 'Drag onto a shape')
            })])

        def lines = [
            line : { from, to -> new DiagramConnector(from, to) },
            arrow: { from, to -> new DiagramConnector(from, to).tap { targetMark = Mark.ARROW; dashed = true; addLabel('uses') } },
            elbow: { from, to -> new DiagramConnector(from, to).tap { routing = Routing.ORTHOGONAL; targetMark = Mark.TRIANGLE } },
            owns : { from, to -> new DiagramConnector(from, to).tap { sourceMark = Mark.FILLED_DIAMOND; addLabel('1', 0.1); addLabel('0..*', 0.9) } }]

        stage(title: 'Diagram surface', width: 1120, height: 720, visible: true) {
            scene {
                borderPane {
                    top { commandBar(id: 'bar') }
                    left { paletteView(id: 'palette', model: tools, renderStrategy: 'titledPane', prefWidth: 190) }
                    center {
                        diagramSurface(id: 'surface', showGrid: true) {
                            diagramShape(id: 'basket', x: 40, y: 190, width: 120, height: 60) { label('Basket') }
                            diagramShape(id: 'gateway', x: 260, y: 60, width: 130, height: 330) { label('Shop gateway') }
                            diagramShape(id: 'proxy', x: 160, y: 300, width: 100, height: 40) { label('Orders proxy') }
                            diagramShape(id: 'stock', x: 560, y: 110, width: 130, height: 60) { label('Stock') }
                            diagramShape(id: 'payment', x: 560, y: 300, width: 130, height: 60) { label('Payment') }
                            diagramShape(id: 'customer', x: 70, y: 440, width: 130, height: 60, outline: 'ellipse') { label('Customer') }
                            diagramFrame('alt', id: 'alt', x: 470, y: 50, width: 320, height: 350)
                            diagramConnector('reserve', from: 'gateway', to: 'stock', targetMark: 'arrow', dashed: true)
                            diagramConnector(from: 'gateway', to: 'payment', targetMark: 'arrow', routing: 'orthogonal') {
                                connectorLabel('pay', position: 0.5)
                            }
                            diagramConnector(from: 'customer', to: 'basket', sourceMark: 'filled_diamond')
                        }
                    }
                    bottom { label(id: 'status', padding: 8) }
                }
            }
        }

        // What the palette drops. A colour needs a shape to land on, and is told which one is under it.
        surface.dropRule = { drop -> drop.data in colours.keySet() }
        surface.onDrop = { drop ->
            if (drop.data in colours.keySet()) {
                def shape = drop.target
                if (shape) {
                    def was = shape.style, now = "-fx-text-background-color: #1f2328; -fx-background-color: -fx-text-background-color, ${colours[drop.data]};".toString()
                    surface.undoManager.execute('Colour', { shape.style = now }, { shape.style = was })
                }
                return null
            }
            switch (drop.data) {
                case 'box': return new DiagramShape(0, 0, 120, 60, new Label('Box'))
                case 'oval': return new DiagramShape(0, 0, 120, 60, new Label('Oval')).tap { outline = DiagramShape.Outline.ELLIPSE }
                case 'note': return new DiagramShape(0, 0, -1, -1, new Label('A note grows with its text'))
                case 'frame': return new DiagramFrame('opt', 0, 0, 260, 180)
            }
        }

        // A click picks a tool up instead
        palette.onItemActivated = { item ->
            if (lines[item.id]) surface.armConnect(lines[item.id]) else surface.armPlace(item.id)
            surface.requestFocus()
        }

        surface.with { s ->
            [undoManager.undoAction, undoManager.redoAction, null, deleteAction, groupAction, ungroupAction, toFrontAction,
             toBackAction, null, zoomOutAction, zoomInAction, zoomToFitAction].each {
                bar.items.add(it ? iconButton(it, contentDisplay: 'GRAPHIC_ONLY', tooltip: new Tooltip(it.name)) : separator())
            }
        }
        def snap = checkBox('Snap to grid')
        snap.selectedProperty().bindBidirectional(surface.snapToGridProperty())
        def dark = checkBox('Dark', onAction: { Theme.setDark(surface.scene, it.source.selected) })
        bar.items.addAll(snap, dark)

        def describe = {
            def names = surface.selection.collect { it.id ?: it.class.simpleName.replace('Diagram', '').toLowerCase() }
            status.text = "${Math.round(surface.zoom * 100)}%   " + (names ? "Selected: ${names.join(', ')}" : 'Ctrl+wheel zooms. Hold Space and drag to move about. Hold Alt to drag without snapping.')
        }
        surface.selection.addListener({ describe() } as javafx.beans.InvalidationListener)
        surface.zoomProperty().addListener({ describe() } as javafx.beans.InvalidationListener)
        describe()
    }
}
