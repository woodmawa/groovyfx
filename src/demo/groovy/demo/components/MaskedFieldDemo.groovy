package demo.components

import groovyx.javafx.GroovyFX
import groovyx.javafx.SceneGraphBuilder

GroovyFX.start {
    SceneGraphBuilder sgb = delegate as SceneGraphBuilder
    sgb.with {
        stage(title: 'MaskedField Demo', width: 450, height: 320, visible: true) {
            scene {
                vbox(spacing: 12, style: '-fx-padding: 24;') {
                    label(text: 'MaskedField — positional input masks',
                          style: '-fx-font-size: 14; -fx-font-weight: bold;')

                    label(text: 'Date (DD/MM/YYYY):')
                    maskedField(mask: '##/##/####')

                    label(text: 'Phone ((###) ###-####):')
                    maskedField(mask: '(###) ###-####')

                    label(text: 'Time (HH:MM):')
                    maskedField(mask: '##:##')

                    label(text: 'Postcode (AA## #AA):')
                    maskedField(mask: 'AA## #AA')

                    label(text: 'Mask chars: # = digit, A = letter, * = any',
                          style: '-fx-text-fill: gray; -fx-font-size: 11;')
                }
            }
        }
    }
}
