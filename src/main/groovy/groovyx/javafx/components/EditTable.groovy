/*
 * SPDX-License-Identifier: Apache-2.0
 */
package groovyx.javafx.components

import javafx.beans.property.ReadOnlyObjectWrapper
import javafx.beans.value.ChangeListener
import javafx.css.PseudoClass
import javafx.scene.control.CheckBox
import javafx.scene.control.ComboBox
import javafx.scene.control.TableCell
import javafx.scene.control.TableColumn
import javafx.scene.control.TableView
import javafx.scene.control.TextField
import javafx.scene.control.Tooltip
import javafx.scene.input.KeyCode
import javafx.scene.input.KeyEvent

/**
 * A table whose cells are edited in place: as text, from a list, or with a tick.
 *
 * <pre>{@code
 * editTable(id: 'people') {
 *     textColumn('Name', read: { it.name }, write: { person, text -> person.name = text })
 *     choiceColumn('Role', options: ['User', 'Admin'], read: { it.role }, write: { person, role -> person.role = role })
 *     checkColumn('Active', read: { it.active }, write: { person, on -> person.active = on })
 * }
 * people.rows = team
 * }</pre>
 *
 * <p>Click a selected cell, double-click or press F2 to edit it. Enter keeps the text, Tab keeps it and goes to the next
 * cell, leaving keeps it, and Escape puts it back. To refuse a value, throw an {@link IllegalArgumentException} from
 * {@code write}: the cell turns red with the message, which {@code onProblem} gets too. A column without {@code write}
 * is only for reading. Set {@code rows} again after changing them elsewhere.</p>
 *
 * <p>Style class: {@code groovyfx-edit-table}</p>
 */
class EditTable extends TableView<Object> {

    private static final PseudoClass ERROR = PseudoClass.getPseudoClass('error')

    /** Called with the message when a value is refused. */
    Closure onProblem
    /** Called with the text field, the column's title and the row when text is about to be edited, to add help with typing. */
    Closure onEditor

    EditTable() {
        styleClass.add('groovyfx-edit-table')
        setEditable(true)
        setColumnResizePolicy(CONSTRAINED_RESIZE_POLICY_FLEX_NEXT_COLUMN)
    }

    /** Show these, keeping the selection on the same object. */
    void setRows(List<?> rows) {
        boolean same = rows.size() == items.size() && (0..<rows.size()).every { rows[it].is(items[it]) }
        if (!same) {
            def chosen = selectionModel.selectedItem
            items.setAll(rows)
            int at = chosen == null ? -1 : rows.findIndexOf { it.is(chosen) }
            if (at >= 0) selectionModel.select(at) else selectionModel.clearSelection()
        }
        if (editingCell == null) refresh()
    }

    List<?> getRows() { items }

    TableColumn textColumn(Map options, String title) { column(title, options) { new TextCell(this, options.write) } }

    TableColumn choiceColumn(Map options, String title) { column(title, options) { new ChoiceCell(this, options.options, options.write) } }

    TableColumn checkColumn(Map options, String title) { column(title, options) { new CheckCell(this, options.write) } }

    private TableColumn column(String title, Map options, Closure<TableCell> cell) {
        def c = new TableColumn<Object, Object>(title)
        c.sortable = false
        c.reorderable = false
        c.editable = options.write != null
        if (options.width) c.prefWidth = options.width as double
        c.cellValueFactory = { new ReadOnlyObjectWrapper(options.read.call(it.value)) }
        c.cellFactory = { cell.call() }
        columns.add(c)
        c
    }

    /** Select a row and start editing one of its columns. */
    void editRow(Object row, String title) {
        int at = items.findIndexOf { it.is(row) }
        if (at < 0) return
        scrollTo(at)
        selectionModel.select(at)
        layout()
        edit(at, columns.find { it.text == title })
    }

    /** Write a value. Returns the reason when it is refused. */
    private String store(Closure write, Object row, Object value) {
        try {
            write.call(row, value)
            null
        } catch (IllegalArgumentException bad) {
            onProblem?.call(bad.message)
            bad.message ?: 'That value is not allowed'
        }
    }

    private static class TextCell extends TableCell<Object, Object> {
        private final EditTable table
        private final Closure write
        private TextField field

        TextCell(EditTable table, Closure write) { this.table = table; this.write = write }

        @Override
        protected void updateItem(Object value, boolean empty) {
            super.updateItem(value, empty)
            if (field) return
            text = empty ? null : value?.toString()
            graphic = null
        }

        @Override
        void startEdit() {
            if (write == null || isEmpty() || field) return
            super.startEdit()
            if (!isEditing()) return
            def f = new TextField(item?.toString() ?: '')
            field = f
            f.addEventFilter(KeyEvent.KEY_PRESSED) { KeyEvent e -> if (e.code == KeyCode.ESCAPE && !e.consumed) { cancelEdit(); e.consume() } }
            // as handlers, so that help with typing gets Enter and Tab first
            f.addEventHandler(KeyEvent.KEY_PRESSED) { KeyEvent e ->
                if (e.code == KeyCode.ENTER) { finish(false); e.consume() }
                else if (e.code == KeyCode.TAB) { next(e.shiftDown); e.consume() }
            }
            table.onEditor?.call(f, tableColumn.text, tableRow.item)
            f.setOnAction { finish(false) }
            f.focusedProperty().addListener({ obs, was, now -> if (!now && f.is(field)) finish(true) } as ChangeListener)
            text = null
            graphic = f
            f.requestFocus()
            f.selectAll()
        }

        /** Keep the text. One that is refused stays for putting right, or goes if the user has left. */
        private boolean finish(boolean leaving) {
            def f = field, row = tableRow?.item, was = item?.toString() ?: ''
            if (!f) return true
            if (f.text != was && row != null) {
                def typed = f.text
                def problem = table.store(write, row, typed)
                if (problem && !leaving) {
                    f.pseudoClassStateChanged(ERROR, true)
                    f.tooltip = new Tooltip(problem)
                    return false
                }
            }
            cancelEdit()
            table.refresh()
            if (!leaving) table.requestFocus()
            true
        }

        private void next(boolean back) {
            int row = index
            def able = table.columns.findAll { it.editable }
            def to = able[able.indexOf(tableColumn) + (back ? -1 : 1)]
            if (finish(false) && to) { table.layout(); table.edit(row, to) }
        }

        @Override
        void cancelEdit() {
            field = null
            super.cancelEdit()
            updateItem(item, isEmpty())
        }
    }

    private static class ChoiceCell extends TableCell<Object, Object> {
        private final EditTable table
        private final Object options
        private final Closure write
        private ComboBox<Object> box

        ChoiceCell(EditTable table, Object options, Closure write) { this.table = table; this.options = options; this.write = write }

        @Override
        protected void updateItem(Object value, boolean empty) {
            super.updateItem(value, empty)
            if (box) return
            text = empty ? null : value?.toString()
            graphic = null
        }

        @Override
        void startEdit() {
            if (write == null || isEmpty() || box) return
            super.startEdit()
            if (!isEditing()) return
            def row = tableRow.item
            box = new ComboBox<Object>()
            box.items.setAll(options instanceof Closure ? options.call(row) : options)
            box.selectionModel.select(item)
            box.maxWidth = Double.MAX_VALUE
            box.setOnAction {
                def picked = box?.value
                if (box == null) return
                cancelEdit()
                table.store(write, row, picked)
                table.refresh()
            }
            box.setOnHidden { if (box) cancelEdit() }
            text = null
            graphic = box
            box.requestFocus()
            box.show()
        }

        @Override
        void cancelEdit() {
            box = null
            super.cancelEdit()
            updateItem(item, isEmpty())
        }
    }

    private static class CheckCell extends TableCell<Object, Object> {
        private final CheckBox box = new CheckBox()

        CheckCell(EditTable table, Closure write) {
            alignment = javafx.geometry.Pos.CENTER
            box.disable = write == null
            box.setOnAction {
                table.store(write, tableRow.item, box.selected)
                table.refresh()
            }
        }

        @Override void startEdit() {}

        @Override
        protected void updateItem(Object value, boolean empty) {
            super.updateItem(value, empty)
            box.selected = value as boolean
            graphic = empty ? null : box
        }
    }
}
