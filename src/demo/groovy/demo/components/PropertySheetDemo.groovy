package demo.components

import groovyx.javafx.GroovyFX
import groovyx.javafx.appsupport.UndoManager
import javafx.scene.paint.Color

/** Click a shape, then change it in the sheet. Every change can be undone. */
GroovyFX.start {
    def history = new UndoManager()

    stage(title: 'Property Sheet Demo', width: 760, height: 420, visible: true) {
        scene {
            borderPane {
                top {
                    commandBar {
                        iconButton(history.undoAction)
                        iconButton(history.redoAction)
                    }
                }
                center {
                    pane {
                        rectangle(id: 'box', x: 40, y: 40, width: 140, height: 90, fill: Color.STEELBLUE, stroke: Color.BLACK,
                                  onMousePressed: { sheet.target = box })
                        rectangle(id: 'other', x: 220, y: 140, width: 100, height: 100, fill: Color.INDIANRED,
                                  onMousePressed: { sheet.target = other })
                    }
                }
                right {
                    propertySheet(id: 'sheet', prefWidth: 320, target: box, undoManager: history) {
                        propertyItem('Left', property: 'x', category: 'Place')
                        propertyItem('Top', property: 'y', category: 'Place')
                        propertyItem('Width', property: 'width', category: 'Size',
                                     validate: { it > 0 ? null : 'The width must be more than nothing' })
                        propertyItem('Height', property: 'height', category: 'Size')
                        propertyItem('Fill', property: 'fill', category: 'Look')
                        propertyItem('Outline', property: 'strokeWidth', category: 'Look', description: 'Thickness of the line around the shape')
                        propertyItem('Shown', property: 'visible', category: 'Look')
                    }
                }
            }
        }
    }
}
