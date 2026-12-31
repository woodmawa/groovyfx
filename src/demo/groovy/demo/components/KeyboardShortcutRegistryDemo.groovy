package demo.components

import groovyx.javafx.GroovyFX
import groovyx.javafx.appsupport.KeyboardShortcutRegistry

GroovyFX.start { primaryStage ->
    primaryStage.title = "KeyboardShortcutRegistry Demo"
    primaryStage.width  = 500
    primaryStage.height = 350

    def log = null

    stage(primaryStage) {
        scene { sc ->
            vbox(spacing: 14, padding: 20) {

                label("KeyboardShortcutRegistry", style: "-fx-font-size: 16; -fx-font-weight: bold;")
                label("Try: Ctrl+S (Save), Ctrl+Z (Undo), Ctrl+Shift+Z (Redo), F5 (Refresh)",
                      style: "-fx-text-fill: gray; -fx-wrap-text: true;")

                separator()

                log = textArea(promptText: "Shortcut events appear here...",
                               prefRowCount: 8, editable: false)

                button("Clear Log", onAction: { log.clear() })
            }

            // Register shortcuts after scene is assigned to stage
            def registry = new KeyboardShortcutRegistry()
            registry.register("Ctrl+S")       { e -> log.appendText("Ctrl+S  → Save\n") }
            registry.register("Ctrl+Z")       { e -> log.appendText("Ctrl+Z  → Undo\n") }
            registry.register("Ctrl+Shift+Z") { e -> log.appendText("Ctrl+Shift+Z → Redo\n") }
            registry.register("F5")           { e -> log.appendText("F5 → Refresh\n") }

            primaryStage.showingProperty().addListener { obs, old, showing ->
                if (showing) registry.install(primaryStage.scene)
            }
        }
    }

    primaryStage.show()
}
