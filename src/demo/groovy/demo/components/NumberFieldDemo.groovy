package demo.components

import groovyx.javafx.GroovyFX
import groovyx.javafx.SceneGraphBuilder

GroovyFX.start {
    SceneGraphBuilder sgb = delegate as SceneGraphBuilder
    sgb.with {
        stage(title: 'NumberField Demo', width: 450, height: 300, visible: true) {
            scene {
                vbox(spacing: 12, style: '-fx-padding: 24;') {
                    label(text: 'NumberField — validated numeric input',
                          style: '-fx-font-size: 14; -fx-font-weight: bold;')

                    label(text: 'Age (0 – 150):')
                    def ageField
                    ageField = numberField(min: 0, max: 150, decimalPlaces: 0) {
                        valueProperty().addListener { obs, old, nv ->
                            println "Age changed: $nv"
                        }
                    }

                    label(text: 'Price (0.00 – 9999.99):')
                    numberField(min: 0.0, max: 9999.99, decimalPlaces: 2, value: 9.99)

                    label(text: 'Type a non-number to see the :invalid style applied.')
                }
            }
        }
    }
}
