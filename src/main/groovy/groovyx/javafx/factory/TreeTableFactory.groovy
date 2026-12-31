/*
 * SPDX-License-Identifier: Apache-2.0
 */
package groovyx.javafx.factory

import groovyx.javafx.event.GroovyCallback
import javafx.beans.property.ReadOnlyObjectWrapper
import javafx.beans.value.ChangeListener
import javafx.beans.value.ObservableValue
import javafx.collections.FXCollections
import javafx.scene.control.SelectionMode
import javafx.scene.control.TreeItem
import javafx.scene.control.TreeTableColumn
import javafx.scene.control.TreeTableView
import javafx.scene.control.cell.CheckBoxTreeTableCell
import javafx.scene.control.cell.ComboBoxTreeTableCell
import javafx.scene.control.cell.TextFieldTreeTableCell
import javafx.util.Callback
import javafx.util.StringConverter

/**
 * {@code treeTableView} and {@code treeTableColumn}: a tree whose items have columns.
 *
 * <pre>{@code
 * treeTableView(showRoot: false) {
 *     treeTableColumn('Name', property: 'name', editable: true)
 *     treeTableColumn('Size', property: 'size', type: Integer, converter: { "$it KB" })
 *     treeItem(rootFolder, expanded: true) { treeItem(file) }
 *     onSelect { table, item -> println item?.value }
 * }
 * }</pre>
 *
 * <p>{@code property} reads the tree item's value, which may be a bean, an object with JavaFX
 * properties or a map; it can also be a closure given that value. An {@code editable} column
 * writes the edit back to the same property, as the {@code type} given: a boolean gets a check
 * box, an enum a list, anything else a text field. The table itself becomes editable too.</p>
 */
class TreeTableFactory extends AbstractNodeFactory {

    private static final String EDITABLE = 'groovyfx.editable'

    TreeTableFactory(Class beanClass) { super(beanClass) }

    @Override
    Object newInstance(FactoryBuilderSupport builder, Object name, Object value, Map attributes) {
        def node = super.newInstance(builder, name, value, attributes)
        if (node instanceof TreeTableColumn && value != null) node.text = value.toString()
        node
    }

    @Override
    boolean onHandleNodeAttributes(FactoryBuilderSupport builder, Object node, Map attributes) {
        if (node instanceof TreeTableView) {
            def mode = attributes.remove('selectionMode')
            if (mode != null) {
                node.selectionModel.selectionMode = mode instanceof SelectionMode ? mode : SelectionMode.valueOf(mode.toString().toUpperCase())
            }
            def cells = attributes.remove('cellSelectionEnabled')
            if (cells != null) node.selectionModel.cellSelectionEnabled = cells
        } else {
            configureColumn(node as TreeTableColumn, attributes)
        }
        super.onHandleNodeAttributes(builder, node, attributes)
    }

    private static void configureColumn(TreeTableColumn column, Map attributes) {
        def property = attributes.remove('property')
        def show = attributes.remove('converter') as Closure
        def type = attributes.remove('type') as Class
        if (property == null) return

        column.cellValueFactory = { features -> valueOf(features.value?.value, property) } as Callback

        boolean editable = attributes.editable && !(property instanceof Closure)
        if (editable) {
            column.properties[EDITABLE] = true
            column.onEditCommit = { event ->
                event.rowValue.value[property.toString()] = event.newValue
                event.treeTableView.refresh()   // a plain property does not say that it changed
            }
        }
        if (attributes.containsKey('cellFactory')) return

        if (type in [Boolean, boolean]) {
            column.cellFactory = editable ? checkBoxes(column, property.toString()) : CheckBoxTreeTableCell.forTreeTableColumn(column)
        } else if (editable && type?.enum) {
            column.cellFactory = ComboBoxTreeTableCell.forTreeTableColumn(converter(show, type),
                    FXCollections.observableArrayList(type.enumConstants))
        } else if (editable) {
            column.cellFactory = TextFieldTreeTableCell.forTreeTableColumn(converter(show, type))
        } else if (show) {
            column.cellFactory = { new ShownTreeTableCell(show: show) } as Callback
        }
    }

    /** A tick is an edit at once: it goes straight to the item, without edit mode. */
    private static Callback checkBoxes(TreeTableColumn column, String property) {
        { ignored ->
            new CheckBoxTreeTableCell({ int row ->
                def item = column.treeTableView.getTreeItem(row)?.value
                def ticked = new javafx.beans.property.SimpleBooleanProperty(item?.getAt(property) as boolean)
                ticked.addListener({ o, before, now -> item[property] = now } as ChangeListener)
                ticked
            } as Callback)
        } as Callback
    }

    static ObservableValue valueOf(Object row, Object property) {
        if (row == null) return null
        if (property instanceof Closure) return observable(property.call(row))
        if (row instanceof Map) return observable(row[property])
        def accessor = "${property}Property".toString()
        observable(row.metaClass.respondsTo(row, accessor) ? row."$accessor"() : row[property.toString()])
    }

    private static ObservableValue observable(Object value) {
        value instanceof ObservableValue ? value : new ReadOnlyObjectWrapper(value)
    }

    private static StringConverter converter(Closure show, Class type) {
        new StringConverter() {
            String toString(Object value) { value == null ? '' : (show ? show.call(value) : value).toString() }

            Object fromString(String text) {
                if (type == null || type == String) return text
                text?.trim() ? text.trim().asType(type) : null
            }
        }
    }

    @Override
    void setChild(FactoryBuilderSupport builder, Object parent, Object child) {
        if (child instanceof TreeTableColumn) {
            parent.columns.add(child)
        } else if (child instanceof TreeItem && parent instanceof TreeTableView) {
            parent.root = child
        } else if (child instanceof GroovyCallback && child.property == 'onSelect' && parent instanceof TreeTableView) {
            parent.selectionModel.selectedItemProperty().addListener({ o, before, now ->
                builder.defer { child.closure.call(parent, now) }
            } as ChangeListener)
        } else {
            super.setChild(builder, parent, child)
        }
    }

    @Override
    void onNodeCompleted(FactoryBuilderSupport builder, Object parent, Object node) {
        super.onNodeCompleted(builder, parent, node)
        if (node instanceof TreeTableView && leaves(node.columns).any { it.properties[EDITABLE] }) node.editable = true
    }

    private static List<TreeTableColumn> leaves(List<TreeTableColumn> columns) {
        columns.collectMany { it.columns ? leaves(it.columns) : [it] }
    }

    private static class ShownTreeTableCell extends javafx.scene.control.TreeTableCell {
        Closure show

        @Override
        protected void updateItem(Object value, boolean empty) {
            super.updateItem(value, empty)
            text = empty || value == null ? null : show.call(value)?.toString()
        }
    }
}
