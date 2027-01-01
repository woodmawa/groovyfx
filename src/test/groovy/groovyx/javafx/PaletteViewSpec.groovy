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
}
