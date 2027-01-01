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
import groovyx.javafx.test.FxTestSupport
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
        def (arrow, main) = box.children[0].children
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

    def "a closed group, and a closed list within a list, show that the selected tool is inside"() {
        given:
        def deep = new PaletteItem(id: 'deep', label: 'Deep')
        def box = new PaletteItem(id: 'box', label: 'Box', items: [new PaletteItem(id: 'more', label: 'More', items: [deep])])
        def pv = new PaletteView(renderStrategy: PaletteView.RenderStrategy.TITLED_PANE, selectTools: true, model: new PaletteModel(groups: [
                new PaletteGroup(label: 'Shapes', items: [box]), new PaletteGroup(label: 'Lines', items: [new PaletteItem(id: 'line', label: 'Line')])]))
        def (shapes, lines) = pv.titledPaneContainer.children
        def marked = { node -> node.pseudoClassStates*.pseudoClassName.contains("holds-selected") }
        def arrow = pv.expandArrows[box]

        when: pv.selectedTool = deep
        then: marked(arrow.parent) && !marked(shapes)
        when: arrow.fire()
        then: !marked(arrow.parent)
        when: shapes.expanded = false
        then: marked(shapes) && !marked(lines)
        when: pv.selectedTool = null
        then: !marked(shapes)
    }

    def "a related tool that is picked takes its item's place, and the item goes in the list"() {
        given:
        def usage = new PaletteItem(id: 'usage', label: 'Usage', items: ['Abstraction', 'Trace'].collect { new PaletteItem(id: it, label: it) })
        def model = new PaletteModel(groups: [new PaletteGroup(label: 'Lines', items: [usage])])
        def pv = new PaletteView(renderStrategy: PaletteView.RenderStrategy.TITLED_PANE, selectTools: true, stripTools: [usage], model: model)
        def row = { pv.expandArrows[usage].parent }
        def shown = { [row().children[1].text] + row().parent.children[1].children*.text }
        def pick = { String name -> pv.itemButtons.values().find { it.text == name }.fire() }
        expect: shown() == ['Usage', 'Abstraction', 'Trace']
        when:
        pv.expandArrows[usage].fire()
        pick('Abstraction')
        then: shown() == ['Abstraction', 'Usage', 'Trace'] && highlighted(pv) == ['Abstraction'] && usage.expanded
        pv.top.items.last().children[0].accessibleText == 'Abstraction'
        when: "it is used, and the palette is rebuilt"
        pv.selectedTool = null
        pv.model = new PaletteModel(groups: [])
        pv.model = model
        then: shown() == ['Abstraction', 'Usage', 'Trace']
        when: pick('Usage')
        then: shown() == ['Usage', 'Abstraction', 'Trace']
        when: "one is picked in the strip"
        pv.top.items.last().children[1].items[2].fire()
        then: shown() == ['Trace', 'Usage', 'Abstraction']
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

    static PaletteView sections(Map options = [:]) {
        def settings = options.findAll { it.key != 'pinned' }
        new PaletteView([renderStrategy: PaletteView.RenderStrategy.TITLED_PANE] + settings + [model: new PaletteModel(groups: ['One', 'Two', 'Three'].collect {
            new PaletteGroup(label: it, pinned: it in options.pinned, items: [new PaletteItem(id: it, label: it)])
        })])
    }
    static List opened(PaletteView pv) { pv.sections.findAll { it.value.expanded }*.key*.label }
    static pinOf(PaletteView pv, String label) {
        pv.sections.find { it.key.label == label }.value.graphic.children.last().children[0]
    }
    static toggle(PaletteView pv, String label) { def p = pv.sections.find { it.key.label == label }.value; p.expanded = !p.expanded }

    def "opening a section closes the others, apart from pinned ones"() {
        given: def pv = sections()
        expect: opened(pv) == ['One']
        when: toggle(pv, 'Two')
        then: opened(pv) == ['Two']
        !pinOf(pv, 'One').parent.visible && pinOf(pv, 'Two').parent.visible
        when:
        pinOf(pv, 'Two').fire()
        toggle(pv, 'Three')
        then: opened(pv) == ['Two', 'Three']
        when: toggle(pv, 'One')
        then: opened(pv) == ['One', 'Two']
        when: "unpinned, it is the one that stays"
        pinOf(pv, 'Two').fire()
        then: opened(pv) == ['Two']
        when: "the open one can be closed too"
        toggle(pv, 'Two')
        then: opened(pv) == []
    }

    def "sections stay as they are with concertina off, and the model keeps what the user did"() {
        given: def pv = sections(concertina: false)
        expect: opened(pv) == ['One', 'Two', 'Three'] && !pinOf(pv, 'One').parent.visible
        when: toggle(pv, 'Two')
        then: opened(pv) == ['One', 'Three'] && !pv.model.groups[1].expanded
        when: pv.concertina = true
        then: opened(pv) == ['One']
    }

    def "opening a tool's related tools closes those beside it, apart from pinned ones, and a rebuild keeps them"() {
        given:
        def items = ['A', 'B', 'C'].collect { new PaletteItem(id: it, label: it, items: [new PaletteItem(id: it + 1, label: it + 1)]) }
        def elsewhere = new PaletteItem(id: 'D', label: 'D', expanded: true, items: [new PaletteItem(id: 'D1', label: 'D1')])
        def model = new PaletteModel(groups: [new PaletteGroup(label: 'One', items: items), new PaletteGroup(label: 'Two', items: [elsewhere])])
        def pv = new PaletteView(renderStrategy: PaletteView.RenderStrategy.TITLED_PANE, model: model)
        def open = { items.findAll { it.expanded }*.id }
        def arrow = { pv.expandArrows[it] }
        def pin = { arrow(it).parent.children.last().children[0] }
        when: arrow(items[0]).fire()
        then: open() == ['A'] && pin(items[0]).parent.visible && !pin(items[1]).parent.visible
        when: arrow(items[1]).fire()
        then: open() == ['B'] && elsewhere.expanded
        when:
        pin(items[1]).fire()
        arrow(items[2]).fire()
        then: open() == ['B', 'C']
        when: "another model is shown, and then this one again"
        pv.model = new PaletteModel(groups: [])
        pv.model = model
        then: open() == ['B', 'C'] && arrow(items[1]).selected && pin(items[1]).selected
        when: pin(items[1]).fire()
        then: open() == ['B']
        when:
        pv.concertina = false
        arrow(items[0]).fire()
        then: open() == ['A', 'B'] && !pin(items[0]).parent.visible
    }

    def "a click on the pin pins the section and doesn't close it"() {
        given:
        def pv = sections()
        FxTestSupport.runFx {
            new javafx.scene.Scene(pv, 200, 400)
            pv.applyCss()
            pv.layout()
            def pin = pinOf(pv, 'One')
            [javafx.scene.input.MouseEvent.MOUSE_PRESSED, javafx.scene.input.MouseEvent.MOUSE_RELEASED].each { type ->
                javafx.event.Event.fireEvent(pin, new javafx.scene.input.MouseEvent(type, 3, 3, 3, 3, javafx.scene.input.MouseButton.PRIMARY, 1,
                        false, false, false, false, type == javafx.scene.input.MouseEvent.MOUSE_PRESSED, false, false, false, false, true, null))
            }
        }
        expect: pv.model.groups[0].pinned && opened(pv) == ['One']
    }

    def "Escape puts the tool down while the palette has the focus"() {
        given: def pv = sections(selectTools: true)
        when:
        pv.selectedTool = pv.model.groups[0].items[0]
        javafx.event.Event.fireEvent(pv, new javafx.scene.input.KeyEvent(javafx.scene.input.KeyEvent.KEY_PRESSED, '', '',
                javafx.scene.input.KeyCode.ESCAPE, false, false, false, false))
        then: pv.selectedTool == null
    }

    def "a section pinned in the model starts open"() {
        expect: opened(sections(pinned: ['Three'])) == ['One', 'Three']
    }

    def "a strip tool with related tools remembers the one picked last"() {
        given:
        def link = new PaletteItem(id: 'link', label: 'Note link', icon: 'line')
        def note = new PaletteItem(id: 'note', label: 'Note', icon: 'note', items: [link])
        def model = new PaletteModel(groups: [new PaletteGroup(label: 'Common', items: [note])])
        def pv = new PaletteView(renderStrategy: PaletteView.RenderStrategy.TITLED_PANE, selectTools: true, stripTools: [note], model: model)
        def (main, more) = pv.top.items.last().children
        def lit = { main.pseudoClassStates*.pseudoClassName.contains('selected') }

        expect: more.items*.text == ['Note', 'Note link']
        when: main.fire()
        then: pv.selectedTool.is(note) && lit() && highlighted(pv) == ['Note']
        when: more.items[1].fire()
        then: pv.selectedTool.is(link) && lit() && main.accessibleText == 'Note link'
        when: pv.selectedTool = null
        then: !lit() && main.accessibleText == 'Note link'
        when: main.fire()
        then: pv.selectedTool.is(link)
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
