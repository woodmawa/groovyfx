package demo.components

import groovyx.javafx.GroovyFX
import groovyx.javafx.SceneGraphBuilder

GroovyFX.start {
    SceneGraphBuilder sgb = delegate as SceneGraphBuilder
    sgb.with {
        stage(title: 'TagInput Demo', width: 500, height: 300, visible: true) {
            scene {
                vbox(spacing: 16, style: '-fx-padding: 24;') {
                    label(text: 'TagInput — type and press Enter or , to add a tag',
                          style: '-fx-font-size: 14; -fx-font-weight: bold;')

                    label(text: 'Technologies:')
                    def techTags = tagInput(placeholder: 'Add technology...', tags: ['Groovy', 'JavaFX'])

                    label(text: 'Labels:')
                    tagInput(placeholder: 'Add label...')

                    button('Show Tags') {
                        onAction { e ->
                            println "Technologies: ${techTags.tags}"
                        }
                    }
                }
            }
        }
    }
}
