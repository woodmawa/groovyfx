package demo.components

import groovyx.javafx.GroovyFX
import javafx.scene.paint.Color

GroovyFX.start {
    stage(title: "Badge Demo", width: 520, height: 240, visible: true) {
        scene {
            vbox(spacing: 12, padding: 16, alignment: 'CENTER') {
                label("Badges")

                hbox(spacing: 10, alignment: 'CENTER') {
                    badge("Default")
                    badge("New", variant: 'primary')
                    badge("OK", variant: 'success')
                    badge("Check", variant: 'warning')
                    badge("Hot", variant: 'danger')
                    badge("Own colour", backgroundFill: Color.PURPLE)
                }
            }
        }
    }
}
