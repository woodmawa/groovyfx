package demo.components

import groovyx.javafx.GroovyFX
import groovyx.javafx.components.palette.PaletteGroup
import groovyx.javafx.components.palette.PaletteItem
import groovyx.javafx.components.palette.PaletteModel

/**
 * Demonstrates both PaletteView rendering strategies:
 *  - TREE_VIEW (left panel) — default hierarchical tree with mode rail
 *  - TITLED_PANE (right panel) — collapsible groups with button items. Opening one closes the other, unless it is pinned
 */
GroovyFX.start {
    def model = new PaletteModel(groups: [
        new PaletteGroup(label: "Shapes", icon: "box", expanded: true, items: [
            new PaletteItem(id: "rect",    label: "Rectangle",  icon: null, enabled: true),
            new PaletteItem(id: "circle",  label: "Circle",     icon: null, enabled: true),
            new PaletteItem(id: "polygon", label: "Polygon",    icon: null, enabled: false),
        ]),
        new PaletteGroup(label: "Connectors", icon: "line", expanded: true, items: [
            new PaletteItem(id: "line",  label: "Line",    enabled: true),
            new PaletteItem(id: "arrow", label: "Arrow",   enabled: true, items: [
                new PaletteItem(id: "elbow", label: "Right-angled arrow", enabled: true)]),
        ])
    ])

    stage(title: "PaletteView Strategies Demo", width: 700, height: 400, show: true) {
        scene {
            hbox(spacing: 0) {
                // Left: TREE_VIEW strategy (default)
                vbox(spacing: 4, minWidth: 200) {
                    label(text: "TREE_VIEW strategy", style: "-fx-font-weight:bold; -fx-padding:4")
                    def tree = paletteView(model: model,
                            onItemSelected: { item -> println "Selected:  ${item.label}" },
                            onItemActivated: { item -> println "Activated: ${item.label}" })
                    tree.setPrefSize(300, 360)
                }

                separator(orientation: VERTICAL)

                // Right: TITLED_PANE strategy
                vbox(spacing: 4, minWidth: 200) {
                    label(text: "TITLED_PANE strategy", style: "-fx-font-weight:bold; -fx-padding:4")
                    def panes = paletteView(model: model, renderStrategy: "titledPane",
                            onItemActivated: { item -> println "Activated: ${item.label}" })
                    panes.setPrefSize(200, 360)
                }
            }
        }
    }
}
