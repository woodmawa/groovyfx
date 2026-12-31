package demo.components

import groovyx.javafx.GroovyFX
import groovyx.javafx.components.Icon
import javafx.scene.paint.Color

GroovyFX.start {
    stage(title: "Icon Demo", width: 620, height: 300, visible: true) {
        scene {
            vbox(spacing: 14, padding: 16, alignment: 'CENTER') {
                label("Built-in icons")
                flowPane(hgap: 18, vgap: 14, alignment: 'CENTER') {
                    Icon.builtInNames.each { name ->
                        vbox(spacing: 6, alignment: 'CENTER') {
                            icon(name: name, size: 28)
                            label(name)
                        }
                    }
                }

                hbox(spacing: 8, alignment: 'CENTER') {
                    icon(name: "info", size: 20, fill: Color.DODGERBLUE)
                    label("With a colour of its own", style: "-fx-font-size: 14px;")
                }
            }
        }
    }
}
