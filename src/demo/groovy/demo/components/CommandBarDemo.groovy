package demo.components

import groovyx.javafx.GroovyFX
import groovyx.javafx.SceneGraphBuilder

GroovyFX.start {
    SceneGraphBuilder sgb = delegate as SceneGraphBuilder
    sgb.with {
        stage(title: 'CommandBar Demo', width: 600, height: 300, visible: true) {
            scene {
                borderPane {
                    top {
                        commandBar {
                            button('New',  onAction: { println 'New clicked' })
                            button('Open', onAction: { println 'Open clicked' })
                            button('Save', onAction: { println 'Save clicked' })
                            separator()
                            button('Undo', onAction: { println 'Undo clicked' })
                            button('Redo', onAction: { println 'Redo clicked' })
                            separator()
                            button('Delete', onAction: { println 'Delete clicked' })
                        }
                    }
                    center {
                        label(text: 'CommandBar above — lightweight toolbar for common actions',
                              style: '-fx-padding: 20; -fx-font-size: 14;')
                    }
                }
            }
        }
    }
}
