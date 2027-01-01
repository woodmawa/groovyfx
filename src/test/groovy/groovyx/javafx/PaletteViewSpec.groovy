/*
 * SPDX-License-Identifier: Apache-2.0
 *
 * Copyright 2011-2024 the original author or authors.
 */
package groovyx.javafx

import groovyx.javafx.components.PaletteView
import groovyx.javafx.components.palette.PaletteGroup
import groovyx.javafx.components.palette.PaletteItem
import groovyx.javafx.components.palette.PaletteModel
import spock.lang.Specification

class PaletteViewSpec extends Specification {

    def "default render strategy is TREE_VIEW"() {
        given: def pv = new PaletteView()
        expect: pv.renderStrategy == PaletteView.RenderStrategy.TREE_VIEW
    }

    def "render strategy can be set to TITLED_PANE"() {
        given: def pv = new PaletteView()
        when: pv.renderStrategy = PaletteView.RenderStrategy.TITLED_PANE
        then: pv.renderStrategy == PaletteView.RenderStrategy.TITLED_PANE
    }

    def "setModel stores the model"() {
        given:
        def pv = new PaletteView()
        def model = new PaletteModel(groups: [
            new PaletteGroup(label: "Shapes", items: [
                new PaletteItem(id: "rect", label: "Rectangle", enabled: true)
            ])
        ])
        when: pv.model = model
        then: pv.model == model
    }

    def "buildGroup returns a TitledPane with item buttons"() {
        given:
        def pv = new PaletteView()
        def group = new PaletteGroup(
            label: "Tools",
            expanded: true,
            collapsible: true,
            items: [
                new PaletteItem(id: "pen", label: "Pen", enabled: true),
                new PaletteItem(id: "eraser", label: "Eraser", enabled: false)
            ]
        )
        when:
        def tp = pv.buildGroup(group)
        then:
        tp != null
        tp.text == "Tools"
        tp.expanded
    }

    def "buildItemButton sets label and disabled state"() {
        given:
        def pv = new PaletteView()
        def item = new PaletteItem(id: "paste", label: "Paste", enabled: false)
        when:
        def btn = pv.buildItemButton(item)
        then:
        btn.text == "Paste"
        btn.disabled
    }

    def "onItemActivated closure fires when button clicked"() {
        given:
        def pv = new PaletteView()
        def activated = []
        pv.onItemActivated = { item -> activated << item }
        def item = new PaletteItem(id: "copy", label: "Copy", enabled: true)
        when:
        def btn = pv.buildItemButton(item)
        btn.fire()
        then:
        activated.size() == 1
        activated[0] == item
    }

    def "an item with related tools opens to show them"() {
        given:
        def pv = new PaletteView()
        def activated = []
        pv.onItemActivated = { activated << it.id }
        def item = new PaletteItem(id: "line", label: "Line", items: [
            new PaletteItem(id: "dashed", label: "Dashed line"), new PaletteItem(id: "arrow", label: "Arrow")])
        when:
        def box = pv.buildRelatedTools(item)
        def (main, arrow) = box.children[0].children
        def related = box.children[1]
        then: !related.visible && !related.managed
        when:
        arrow.fire()
        related.children[1].fire()
        main.fire()
        then:
        related.visible && related.managed
        activated == ["arrow", "line"]
    }

    def "related tools appear under their item in the tree"() {
        given: def pv = new PaletteView()
        when:
        pv.model = new PaletteModel(groups: [new PaletteGroup(label: "Lines", items: [
            new PaletteItem(id: "line", label: "Line", items: [new PaletteItem(id: "arrow", label: "Arrow")])])])
        then: pv.center.root.children[0].children[0].children*.value*.id == ["arrow"]
    }

    def "a palette item can show a built-in icon"() {
        expect: new PaletteView().buildItemButton(new PaletteItem(label: "Frame", icon: "frame")).graphic instanceof groovyx.javafx.components.Icon
    }

    static toolbox() {
        new PaletteModel(groups: [
            new PaletteGroup(label: "Shapes", items: [
                new PaletteItem(id: "box", label: "Box", items: [new PaletteItem(id: "oval", label: "Oval")]),
                new PaletteItem(id: "frame", label: "Frame")]),
            new PaletteGroup(label: "Lines", items: [new PaletteItem(id: "line", label: "Line")])])
    }

    static List highlighted(PaletteView pv) {
        pv.itemButtons.values().findAll { b -> b.pseudoClassStates*.pseudoClassName.contains("selected") }*.text
    }

    def "a clicked tool is highlighted, on its own, until it is put down"() {
        given:
        def pv = new PaletteView(renderStrategy: "TITLED_PANE" as PaletteView.RenderStrategy, selectTools: true, model: toolbox())
        def activated = []
        pv.onItemActivated = { activated << it.id }
        def buttons = pv.itemButtons.values().collectEntries { [it.text, it] }

        expect: "every tool can be picked, nested ones included"
        buttons.keySet() == ["Box", "Oval", "Frame", "Line"] as Set
        buttons.every { name, button ->
            button.fire()
            highlighted(pv) == [name] && pv.selectedTool.label == name
        }
        activated as Set == ["box", "oval", "frame", "line"] as Set

        when: "the tool in hand is clicked again"
        def inHand = pv.selectedTool.label
        buttons[inHand].fire()
        then:
        pv.selectedTool == null
        highlighted(pv) == []
        activated.size() == 4

        when: "the app puts a tool down"
        buttons.Oval.fire()
        pv.selectedTool = null
        then: highlighted(pv) == []
    }

    def "a closed group, and a closed list of related tools, show that the selected tool is inside"() {
        given:
        def pv = new PaletteView(renderStrategy: "TITLED_PANE" as PaletteView.RenderStrategy, selectTools: true, model: toolbox())
        def (shapes, lines) = pv.titledPaneContainer.children
        def marked = { node -> node.pseudoClassStates*.pseudoClassName.contains("holds-selected") }
        def box = pv.itemButtons.values().find { it.text == "Box" }
        def arrow = box.parent.children[1]

        when: pv.selectedTool = pv.model.groups[0].items[0].items[0]
        then: marked(box) && !marked(shapes)
        when: arrow.fire()
        then: !marked(box)
        when:
        shapes.animated = false
        shapes.expanded = false
        then: marked(shapes) && !marked(lines)
        when: pv.selectedTool = null
        then: !marked(shapes)
    }

    def "the strip's arrow is the active tool whenever no other is"() {
        given:
        def zoomed = 0
        def zoom = new groovyx.javafx.appsupport.Action(name: "Zoom in", icon: "zoomIn", onAction: { zoomed++ })
        def pv = new PaletteView(renderStrategy: strategy, selectTools: true, model: toolbox(), stripActions: [zoom])
        def strip = strategy == PaletteView.RenderStrategy.TREE_VIEW ? pv.top.children[0] : pv.top
        def (arrow, zoomIn) = strip.items

        expect: arrow.selected
        when: pv.selectedTool = pv.model.groups[0].items[0]
        then: !arrow.selected
        when: arrow.fire()
        then: arrow.selected && pv.selectedTool == null
        when: "it is clicked while it is already active"
        arrow.fire()
        then: arrow.selected
        when: zoomIn.fire()
        then: zoomed == 1
        where: strategy << PaletteView.RenderStrategy.values()
    }

    def "without selectTools a click is only a button press"() {
        given: def pv = new PaletteView(renderStrategy: "TITLED_PANE" as PaletteView.RenderStrategy, model: toolbox())
        when: pv.itemButtons.values().each { it.fire() }
        then:
        pv.selectedTool == null
        highlighted(pv) == []
    }

    def "the tree keeps its selection and the selected tool together"() {
        given: def pv = new PaletteView(selectTools: true, model: toolbox())
        def oval = pv.model.groups[0].items[0].items[0]
        when: pv.selectedTool = oval
        then: pv.center.selectionModel.selectedItem.value.is(oval)
        when: pv.center.selectionModel.select(pv.center.root.children[1].children[0])
        then: pv.selectedTool.id == "line"
        when: pv.selectedTool = null
        then: pv.center.selectionModel.selectedItem == null
    }
}
