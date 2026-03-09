package demo.components

import groovyx.javafx.GroovyFX

GroovyFX.start { primaryStage ->
    primaryStage.title = "ProgressRing Demo"
    primaryStage.width  = 400
    primaryStage.height = 300

    stage(primaryStage) {
        scene {
            vbox(spacing: 20, padding: 24) {

                label("ProgressRing", style: "-fx-font-size: 16; -fx-font-weight: bold;")

                hbox(spacing: 24, alignment: "CENTER") {
                    vbox(spacing: 6, alignment: "CENTER") {
                        progressRing()
                        label("Indeterminate")
                    }

                    vbox(spacing: 6, alignment: "CENTER") {
                        progressRing(progress: 0.25)
                        label("25%")
                    }

                    vbox(spacing: 6, alignment: "CENTER") {
                        progressRing(progress: 0.75)
                        label("75%")
                    }

                    vbox(spacing: 6, alignment: "CENTER") {
                        progressRing(progress: 1.0)
                        label("Complete")
                    }
                }

                separator()

                hbox(spacing: 24, alignment: "CENTER") {
                    vbox(spacing: 6, alignment: "CENTER") {
                        progressRing(radius: 12)
                        label("Small")
                    }

                    vbox(spacing: 6, alignment: "CENTER") {
                        progressRing(radius: 24)
                        label("Medium")
                    }

                    vbox(spacing: 6, alignment: "CENTER") {
                        progressRing(radius: 40, progress: 0.6)
                        label("Large 60%")
                    }
                }
            }
        }
    }

    primaryStage.show()
}
