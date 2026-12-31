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
                        checkTreeView(id: 'files') {
                            checkTreeItem('All Files', expanded: true) {
                                checkTreeItem('src', expanded: true) {
                                    checkTreeItem('main')
                                    checkTreeItem('test')
                                }
                                checkTreeItem('docs', expanded: true) {
                                    checkTreeItem('api')
                                    checkTreeItem('guides')
                                }
                                checkTreeItem('build')
                            }
                        }
                    }
                    bottom {
                        hbox(spacing: 10, padding: 10, alignment: 'CENTER_LEFT') {
                            button('Show Checked', id: 'show', onAction: {
                                result.text = files.checkedItems.join(', ') ?: 'nothing checked'
                            })
                            label('Tick some boxes, then press the button', id: 'result')
                        }
                    }
                }
            }
        }
    }
}
