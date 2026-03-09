package demo.components

import groovyx.javafx.GroovyFX
import groovyx.javafx.SceneGraphBuilder

GroovyFX.start {
    SceneGraphBuilder sgb = delegate as SceneGraphBuilder
    sgb.with {
        stage(title: 'CheckTreeView Demo', width: 500, height: 450, visible: true) {
            scene {
                borderPane {
                    center {
                        checkTreeView {
                            checkTreeItem('All Files') {
                                checkTreeItem('src') {
                                    checkTreeItem('main')
                                    checkTreeItem('test')
                                }
                                checkTreeItem('docs') {
                                    checkTreeItem('api')
                                    checkTreeItem('guides')
                                }
                                checkTreeItem('build')
                            }
                        }
                    }
                    bottom {
                        button('Show Checked', style: '-fx-padding: 8 16;') {
                            onAction { e ->
                                // In a real app you'd wire to the CheckTreeView reference
                                println 'Click the checkboxes then press this button'
                            }
                        }
                    }
                }
            }
        }
    }
}
