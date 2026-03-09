package demo.components

import groovyx.javafx.GroovyFX

GroovyFX.start { primaryStage ->
    primaryStage.title = "Stepper Demo"
    primaryStage.width  = 600
    primaryStage.height = 400

    stage(primaryStage) {
        scene {
            vbox(spacing: 20, padding: 20) {

                label("Stepper / Wizard", style: "-fx-font-size: 16; -fx-font-weight: bold;")

                stepper(onComplete: { println "Wizard complete!" }) {

                    step(label: "Account") {
                        vbox(spacing: 8, padding: 16) {
                            label("Account Details", style: "-fx-font-weight: bold;")
                            textField(promptText: "Username")
                            passwordField(promptText: "Password")
                        }
                    }

                    step(label: "Profile") {
                        vbox(spacing: 8, padding: 16) {
                            label("Profile Information", style: "-fx-font-weight: bold;")
                            textField(promptText: "Full Name")
                            textField(promptText: "Email address")
                        }
                    }

                    step(label: "Review") {
                        vbox(spacing: 8, padding: 16) {
                            label("Review & Confirm", style: "-fx-font-weight: bold;")
                            label("Check your details above and click Finish.")
                        }
                    }
                }
            }
        }
    }

    primaryStage.show()
}
