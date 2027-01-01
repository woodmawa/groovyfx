/*
 * SPDX-License-Identifier: Apache-2.0
 */
package groovyx.javafx.components

import javafx.beans.property.ReadOnlyStringProperty
import javafx.beans.property.ReadOnlyStringWrapper
import javafx.scene.Node
import javafx.scene.control.ScrollPane
import javafx.scene.control.ToggleButton
import javafx.scene.input.KeyCode
import javafx.scene.input.KeyEvent
import javafx.scene.layout.BorderPane
import javafx.scene.layout.Region
import javafx.scene.layout.VBox

/**
 * Sections listed down the left, with the chosen one beside them. For settings and properties that need a lot of room.
 *
 * <pre>{@code
 * sectionPane(id: 'settings') {
 *     vbox(sectionTitle: 'General') { checkBox('Start with Windows') }
 *     vbox(sectionTitle: 'Colours') { colorButton() }
 * }
 * settings.show(General: { generalForm() }, Colours: { colourForm() })   // each made when it is first looked at
 * }</pre>
 *
 * <p>{@link #show} keeps the chosen section when the new ones have one of the same name.
 * Style classes: {@code groovyfx-section-pane}, {@code groovyfx-section-tabs}, {@code groovyfx-section-tab}.</p>
 */
class SectionPane extends BorderPane {

    private final VBox tabs = new VBox()
    private final Map<String, Object> sections = new LinkedHashMap<>()
    private final ReadOnlyStringWrapper selected = new ReadOnlyStringWrapper(this, 'selected')
    /** What the user last chose, for when the sections in between didn't have it. */
    private String wanted

    /** Called with the name of a section just before it is left. */
    Closure onLeave

    SectionPane() {
        styleClass.add('groovyfx-section-pane')
        tabs.styleClass.add('groovyfx-section-tabs')
        tabs.fillWidth = true
        def list = new ScrollPane(tabs)
        list.fitToWidth = true
        list.fitToHeight = true
        list.hbarPolicy = ScrollPane.ScrollBarPolicy.NEVER
        list.styleClass.add('groovyfx-section-list')
        list.minWidth = Region.USE_PREF_SIZE
        list.minHeight = 0
        setLeft(list)
        tabs.addEventFilter(KeyEvent.KEY_PRESSED) { KeyEvent e ->
            def step = [(KeyCode.DOWN): 1, (KeyCode.UP): -1][e.code]
            if (!step) return
            def names = sections.keySet() as List
            int at = names.indexOf(getSelected()) + step
            if (at in 0..<names.size()) {
                select(names[at])
                tabs.children[at].requestFocus()
            }
            e.consume()
        }
    }

    /** Replace the sections. Each is a node, or a closure that makes one when it is first looked at. */
    void show(Map<String, ?> named) {
        leave()
        sections.clear()
        sections.putAll(named)
        tabs.children.setAll(sections.keySet().collect { tab(it) })
        def first = sections.containsKey(wanted) ? wanted : sections.keySet()[0]
        selected.set(null)
        display(first)
    }

    /** Add one section at the end. */
    void addSection(String name, Object content) {
        sections[name] = content
        tabs.children.add(tab(name))
        if (getSelected() == null) display(name)
    }

    private ToggleButton tab(String name) {
        def b = new ToggleButton(name)
        b.styleClass.add('groovyfx-section-tab')
        b.maxWidth = Double.MAX_VALUE
        b.minWidth = Region.USE_PREF_SIZE
        b.setOnAction { select(name) }
        b
    }

    /** Wide enough for the longest name in bold, and for a scroll bar, so that choosing one moves nothing. */
    @Override
    protected void layoutChildren() {
        def list = (ScrollPane) getLeft()
        double longest = tabs.children.collect { ToggleButton b -> b.prefWidth(-1) }.max() ?: 0
        list.prefWidth = Math.ceil(Math.max(list.prefWidth, longest + 22))
        super.layoutChildren()
    }

    void select(String name) {
        if (!sections.containsKey(name)) return
        wanted = name
        if (name != getSelected()) leave()
        display(name)
    }

    private void leave() { if (getSelected() != null) onLeave?.call(getSelected()) }

    private void display(String name) {
        tabs.children.each { it.selected = it.text == name }        // also keeps a second click from turning it off
        if (name == getSelected()) return
        selected.set(name)
        setCenter(name == null ? null : content(name))
    }

    /** What is in a section, making it if it hasn't been looked at. */
    Node content(String name) {
        def it = sections[name]
        if (it instanceof Closure) sections[name] = it = it.call()
        it as Node
    }

    List<String> getSectionNames() { sections.keySet() as List }
    String getSelected() { selected.get() }
    ReadOnlyStringProperty selectedProperty() { selected.readOnlyProperty }
}
