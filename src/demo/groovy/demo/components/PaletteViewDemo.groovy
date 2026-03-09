package demo.components

import groovyx.javafx.GroovyFX
import groovyx.javafx.components.PaletteView
import groovyx.javafx.components.palette.PaletteGroup
import groovyx.javafx.components.palette.PaletteItem
import groovyx.javafx.components.palette.PaletteModel

/**
 * Demonstrates both PaletteView rendering strategies:
 *  - TREE_VIEW (left panel) — default hierarchical tree with mode rail
 *  - TITLED_PANE (right panel) — collapsible TitledPane groups with button items
 */
GroovyFX.start {
    def model = new PaletteModel(groups: [
        new PaletteGroup(label: "Shapes", expanded: true, items: [
            new PaletteItem(id: "rect",    label: "Rectangle",  icon: null, enabled: true),
            new PaletteItem(id: "circle",  label: "Circle",     icon: null, enabled: true),
            new PaletteItem(id: "polygon", label: "Polygon",    icon: null, enabled: false),
        ]),
        new PaletteGroup(label: "Connectors", expanded: true, items: [
            new PaletteItem(id: "line",  label: "Line",    enabled: true),
            new PaletteItem(id: "arrow", label: "Arrow",   enabled: true),
        ])
    ])

    stage(title: "PaletteView Strategies Demo", width: 700, height: 400, show: true) {
        scene {
            hbox(spacing: 0) {
                // Left: TREE_VIEW strategy (default)
                vbox(spacing: 4, minWidth: 200) {
                    label(text: "TREE_VIEW strategy", style: "-fx-font-weight:bold; -fx-padding:4")
                    def pv1 = new PaletteView()
                    pv1.prefWidth = 200
                    pv1.prefHeight = 360
                    pv1.onItemSelected  = { item -> println "Selected:  ${item.label}" }
                    pv1.onItemActivated = { item -> println "Activated: ${item.label}" }
                    pv1.model = model
                    getChildren().add(pv1)
                }

                javafx.scene.control.Separator(orientation: javafx.geometry.Orientation.VERTICAL)

                // Right: TITLED_PANE strategy
                vbox(spacing: 4, minWidth: 200) {
                    label(text: "TITLED_PANE strategy", style: "-fx-font-weight:bold; -fx-padding:4")
                    def pv2 = new PaletteView()
                    pv2.renderStrategy = PaletteView.RenderStrategy.TITLED_PANE
                    pv2.prefWidth = 200
                    pv2.prefHeight = 360
                    pv2.onItemActivated = { item -> println "Activated: ${item.label}" }
                    pv2.model = model
                    getChildren().add(pv2)
                }
            }
        }
    }
}
