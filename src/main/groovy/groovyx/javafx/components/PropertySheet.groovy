/*
 * SPDX-License-Identifier: Apache-2.0
 */
package groovyx.javafx.components

import groovyx.javafx.appsupport.UndoManager
import javafx.beans.property.ObjectProperty
import javafx.beans.property.SimpleObjectProperty
import javafx.beans.value.ChangeListener
import javafx.beans.value.ObservableValue
import javafx.collections.FXCollections
import javafx.collections.ListChangeListener
import javafx.collections.ObservableList
import javafx.css.PseudoClass
import javafx.geometry.Insets
import javafx.scene.AccessibleRole
import javafx.scene.Node
import javafx.scene.control.CheckBox
import javafx.scene.control.ComboBox
import javafx.scene.control.DatePicker
import javafx.scene.control.Label
import javafx.scene.control.ScrollPane
import javafx.scene.control.TextField
import javafx.scene.layout.BorderPane
import javafx.scene.layout.ColumnConstraints
import javafx.scene.layout.GridPane
import javafx.scene.layout.Priority
import javafx.scene.paint.Color

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/**
 * Shows the properties of an object, each with an editor that suits it.
 *
 * <pre>{@code
 * propertySheet(id: 'sheet', target: shape, undoManager: history) {
 *     propertyItem('Name', property: 'name', category: 'General', description: 'Must be unique')
 *     propertyItem(property: 'visibility', options: ['public', 'private'])
 *     propertyItem('Fill', property: 'fill', type: Color, category: 'Look')
 * }
 * sheet.target = anotherShape
 * }</pre>
 *
 * <p>The target may be a bean, an object with JavaFX properties, or a map. With no items the sheet
 * lists every property it can edit. With an {@code undoManager} each edit is a step in its history.
 * Text and numbers are stored on Enter or when the editor loses focus, everything else at once.
 * When the target has a JavaFX property of that name, the sheet follows it; after changing a
 * plain property elsewhere, call {@link #refresh()}.</p>
 *
 * <p>Style classes: {@code groovyfx-property-sheet}, {@code -category}, {@code -name}, {@code -description}.</p>
 */
class PropertySheet extends BorderPane {

    private static final PseudoClass ERROR = PseudoClass.getPseudoClass('error')

    private final ObjectProperty<Object> target = new SimpleObjectProperty<>(this, 'target')
    private final ObservableList<PropertyItem> items = FXCollections.observableArrayList()
    private final GridPane grid = new GridPane()
    private final Label descriptionLabel = new Label()
    private final Map<PropertyItem, Node> editors = [:]
    private final List<Closure> cleanUp = []
    private boolean refreshing
    /** The object the present editors belong to. While the target changes, that is still the old one. */
    private Object shown

    /** Edits go through this history when there is one. */
    UndoManager undoManager

    /** Called after an edit with the item, the old value and the new one. */
    Closure onEdit

    PropertySheet() {
        styleClass.add('groovyfx-property-sheet')
        setAccessibleRole(AccessibleRole.PARENT)
        grid.columnConstraints.addAll(new ColumnConstraints(90, 120, 200), new ColumnConstraints(hgrow: Priority.ALWAYS, fillWidth: true))
        grid.hgap = 8
        grid.vgap = 4
        def scroller = new ScrollPane(grid)
        scroller.fitToWidth = true
        setCenter(scroller)
        descriptionLabel.styleClass.add('groovyfx-property-description')
        descriptionLabel.wrapText = true
        descriptionLabel.maxWidth = Double.MAX_VALUE
        descriptionLabel.visibleProperty().bind(descriptionLabel.textProperty().isNotEmpty())
        descriptionLabel.managedProperty().bind(descriptionLabel.visibleProperty())
        setBottom(descriptionLabel)
        target.addListener { o, before, now -> build() }
        items.addListener({ build() } as ListChangeListener)
    }

    /** Read every value again. */
    void refresh() { editors.keySet().each { refresh(it) } }

    /** The editor of a property, by the item's name. */
    Node getEditor(String name) { editors.find { it.key.getName() == name }?.value }

    // ---- building

    private void build() {
        commitPending()
        cleanUp.each { it.call() }
        cleanUp.clear()
        editors.clear()
        grid.children.clear()
        descriptionLabel.text = ''
        shown = getTarget()
        if (shown == null) return

        int row = 0
        def byCategory = (items ?: PropertyItem.describe(shown)).groupBy { it.category ?: '' }
        byCategory.each { category, members ->
            if (category) {
                def heading = new Label(category)
                heading.styleClass.add('groovyfx-property-category')
                heading.maxWidth = Double.MAX_VALUE
                grid.add(heading, 0, row++, 2, 1)
            }
            members.each { PropertyItem item ->
                def label = new Label(item.getName())
                label.styleClass.add('groovyfx-property-name')
                def editor = createEditor(item)
                editors[item] = editor
                label.labelFor = editor
                editor.accessibleText = item.getName()
                editor.focusWithinProperty().addListener({ o, before, now ->
                    if (now) descriptionLabel.text = item.description ?: ''
                } as ChangeListener)
                GridPane.setMargin(editor, new Insets(0, 8, 0, 0))
                grid.add(label, 0, row)
                grid.add(editor, 1, row++)
                refresh(item)
                follow(item)
            }
        }
    }

    private Node createEditor(PropertyItem item) {
        def type = item.typeIn(shown)
        def options = item.options ?: (type.enum ? type.enumConstants as List : null)
        Node editor
        if (options) {
            editor = new ComboBox(FXCollections.observableArrayList(options))
        } else if (type in [Boolean, boolean]) {
            editor = new CheckBox()
        } else if (PropertyItem.isNumber(type)) {
            boolean whole = type in [Integer, int, Long, long, Short, short, Byte, byte, BigInteger]
            editor = new NumberField(decimalPlaces: whole ? 0 : -1)
        } else if (javafx.scene.paint.Paint.isAssignableFrom(type)) {
            editor = new ColorField()
        } else if (type == LocalDate) {
            editor = new DatePicker()
        } else if (type == LocalTime) {
            editor = new TimePicker()
        } else if (type == LocalDateTime) {
            editor = new DateTimePicker()
        } else {
            editor = new TextField()
        }
        if (editor instanceof javafx.scene.layout.Region && !(editor instanceof CheckBox)) editor.maxWidth = Double.MAX_VALUE
        editor.disable = !item.writable

        if (editor instanceof TextField) {
            editor.setOnAction { commit(item) }
            editor.focusedProperty().addListener({ o, before, now -> if (!now) commit(item) } as ChangeListener)
        } else {
            FormField.observableFor(editor).addListener({ o, before, now -> commit(item) } as ChangeListener)
        }
        editor
    }

    private void follow(PropertyItem item) {
        ObservableValue source = item.observableIn(shown)
        if (source == null) return
        def listener = { o, before, now -> refresh(item) } as ChangeListener
        source.addListener(listener)
        cleanUp << { source.removeListener(listener) }
    }

    /** Read one value again. */
    void refresh(PropertyItem item) {
        def editor = editors[item]
        if (editor == null || refreshing) return
        refreshing = true
        try {
            def value = item.valueIn(shown)
            if (editor instanceof NumberField) {
                if (value == null) editor.text = '' else editor.value = value as double
            } else if (editor instanceof TextField) editor.text = value?.toString() ?: ''
            else if (editor instanceof CheckBox) editor.selected = value as boolean
            else if (editor instanceof ColorField) editor.value = value instanceof Color ? value : null
            else editor.value = value
            mark(item, null)
        } finally {
            refreshing = false
        }
    }

    // ---- editing

    /** Text still being typed belongs to the old target, and nothing else would store it. */
    private void commitPending() {
        def inUse = editors.find { it.value instanceof TextField && it.value.focused }?.key
        if (inUse) commit(inUse)
    }

    private void commit(PropertyItem item) {
        def editor = editors[item]
        if (refreshing || editor == null || !item.writable) return
        if (editor.pseudoClassStates.contains(NumberField.INVALID)) {
            mark(item, 'This is not a valid value')
            return
        }
        def owner = shown
        def before = item.valueIn(owner)
        def after = entered(editor, item.typeIn(owner))
        if (before == after) {
            refresh(item)
            return
        }
        def problem = item.validate?.call(after)
        mark(item, problem?.toString())
        if (problem) return

        def set = { value ->
            item.store(owner, value)
            if (owner.is(shown)) refresh(item)
        }
        if (undoManager) undoManager.execute("Change ${item.getName()}".toString(), { set(after) }, { set(before) })
        else set(after)
        onEdit?.call(item, before, after)
    }

    private static Object entered(Node editor, Class type) {
        if (editor instanceof NumberField) return editor.text.trim() ? asNumber(editor, type) : null
        FormField.observableFor(editor).value
    }

    private static Object asNumber(NumberField editor, Class type) {
        def wrapper = [(int): Integer, (long): Long, (double): Double, (float): Float, (short): Short, (byte): Byte][type] ?: type
        wrapper == Number ? editor.value : editor.value.asType(wrapper)
    }

    private void mark(PropertyItem item, String problem) {
        def editor = editors[item]
        def before = editor.accessibleHelp
        editor.pseudoClassStateChanged(ERROR, problem as boolean)
        editor.accessibleHelp = problem
        if (problem) descriptionLabel.text = problem
        else if (before) descriptionLabel.text = item.description ?: ''
    }

    Object getTarget() { target.get() }
    void setTarget(Object shown) { target.set(shown) }
    ObjectProperty<Object> targetProperty() { target }

    ObservableList<PropertyItem> getItems() { items }
}
