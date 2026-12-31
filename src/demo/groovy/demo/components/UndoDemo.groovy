package demo.components

import groovyx.javafx.GroovyFX
import groovyx.javafx.SceneGraphBuilder
import groovyx.javafx.appsupport.UndoManager
import groovyx.javafx.components.action.ActionRegistry
import javafx.scene.paint.Color

/**
 * One set of actions drives the ribbon's file menu, the menu bar, the toolbar and the keyboard,
 * and every change goes through an undo history. Drag the shape, or use the buttons.
 */
GroovyFX.start {
    SceneGraphBuilder sgb = delegate as SceneGraphBuilder
    sgb.with {
        def history = new UndoManager()

        actions {
            fxaction(id: 'recolour', name: 'Recolour', icon: 'edit', accelerator: 'Shortcut+R',
                     description: 'Give the shape another colour', onAction: {
                def colours = [Color.STEELBLUE, Color.SEAGREEN, Color.INDIANRED]
                history.change('Recolour', shape.fillProperty(), colours[(colours.indexOf(shape.fill) + 1) % 3])
            })
            fxaction(id: 'reset', name: 'Reset', icon: 'delete', onAction: {
                history.group('Reset') {
                    history.change('x', shape.translateXProperty(), 0d)
                    history.change('y', shape.translateYProperty(), 0d)
                    history.change('colour', shape.fillProperty(), Color.STEELBLUE)
                }
            })
            fxaction(id: 'showSteps', name: 'Show history', selected: true)
        }

        stage(title: 'Undo Demo', width: 700, height: 440, visible: true) {
            scene(id: 'demoScene') {
                borderPane {
                    top {
                        vbox {
                            menuBar {
                                menu('Edit') {
                                    menuItem(history.undoAction)
                                    menuItem(history.redoAction)
                                    separatorMenuItem()
                                    menuItem(recolour)
                                    menuItem(reset)
                                }
                                menu('View') { checkMenuItem(showSteps) }
                            }
                            commandBar {
                                iconButton(history.undoAction)
                                iconButton(history.redoAction)
                                separator()
                                iconButton(recolour)
                                iconButton(reset)
                                separator()
                                iconToggleButton(showSteps)
                            }
                        }
                    }
                    center {
                        pane {
                            rectangle(id: 'shape', x: 60, y: 60, width: 120, height: 80, arcWidth: 12, arcHeight: 12,
                                      fill: Color.STEELBLUE)
                        }
                    }
                    right { listView(id: 'steps', prefWidth: 170) }
                    bottom { label(id: 'state', padding: 8) }
                }
            }
        }

        // A whole drag is one step: the moves share a merge key until the button is released
        def grab
        shape.onMousePressed = { grab = [it.sceneX - shape.translateX, it.sceneY - shape.translateY] }
        shape.onMouseDragged = { e ->
            history.execute(new Move(shape: shape, to: [e.sceneX - grab[0], e.sceneY - grab[1]]), 'drag')
        }
        shape.onMouseReleased = { history.endMerge() }

        def show = {
            steps.items.setAll(history.undoDescriptions)
            state.text = history.modified ? 'Changed since the start' : 'As it was at the start'
        }
        [history.undoAction, history.redoAction].each { it.nameProperty().addListener({ show() } as javafx.beans.InvalidationListener) }
        show()
        steps.visibleProperty().bind(showSteps.selectedProperty())

        // Shortcuts work even for an action that no menu shows
        def registry = new ActionRegistry()
        [recolour, reset, history.undoAction, history.redoAction].each { registry.register(it) }
        registry.install(demoScene)
    }
}

class Move implements UndoManager.Command {
    def shape
    List to
    private List from
    String description = 'Move'

    void execute() {
        from = from ?: [shape.translateX, shape.translateY]
        moveTo(to)
    }

    void undo() { moveTo(from) }

    private void moveTo(List point) {
        shape.translateX = point[0]
        shape.translateY = point[1]
    }
}
