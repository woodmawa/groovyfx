/*
 * SPDX-License-Identifier: Apache-2.0
 *
 * Copyright 2011-2025 the original author or authors.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package groovyx.javafx.components

import javafx.beans.property.BooleanProperty
import javafx.beans.property.IntegerProperty
import javafx.beans.property.SimpleBooleanProperty
import javafx.beans.property.SimpleIntegerProperty
import javafx.beans.property.SimpleStringProperty
import javafx.beans.property.StringProperty
import javafx.collections.FXCollections
import javafx.collections.ListChangeListener
import javafx.collections.ObservableList
import javafx.collections.transformation.FilteredList
import javafx.collections.transformation.SortedList
import javafx.scene.AccessibleRole
import javafx.scene.control.Pagination
import javafx.scene.control.TableColumn
import javafx.scene.control.TableView
import javafx.scene.layout.BorderPane

/**
 * A sortable, filterable, paginated data grid built on top of {@code TableView}.
 *
 * <h3>v1.2 additions</h3>
 * <ul>
 *   <li>{@link #setSortable(boolean)} — enable/disable column sorting (default {@code true})</li>
 *   <li>{@link #setPaginated(boolean)} — show/hide a {@code Pagination} control below the table</li>
 *   <li>{@link #setPageSize(int)} — rows per page when paginated (default {@code 25})</li>
 *   <li>{@link #column(TableColumn)} — DSL synonym for {@link #addColumn(TableColumn)}</li>
 * </ul>
 *
 * Style class: {@code groovyfx-data-grid}
 */
class DataGrid<T> extends BorderPane {

    private final ObservableList<T> sourceItems = FXCollections.observableArrayList()
    private final FilteredList<T> filteredItems
    private final SortedList<T> sortedItems
    final TableView<T> tableView

    private final StringProperty filterText = new SimpleStringProperty(this, 'filterText', '')
    private final BooleanProperty sortable = new SimpleBooleanProperty(this, 'sortable', true)
    private final BooleanProperty paginated = new SimpleBooleanProperty(this, 'paginated', false)
    private final IntegerProperty pageSize = new SimpleIntegerProperty(this, 'pageSize', 25)

    private Closure<Boolean> filterPredicate

    private final ObservableList<T> pageItems = FXCollections.observableArrayList()
    private Pagination paginationControl

    DataGrid() {
        setAccessibleRole(AccessibleRole.TABLE_ROW_ITEM)
        styleClass.add('groovyfx-data-grid')

        filteredItems = new FilteredList<>(sourceItems)
        sortedItems = new SortedList<>(filteredItems)

        tableView = new TableView<>(sortedItems)
        tableView.columnResizePolicy = TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS
        sortedItems.comparatorProperty().bind(tableView.comparatorProperty())
        center = tableView

        filterText.addListener { obs, old, newVal ->
            applyFilter(newVal as String)
        }

        sortable.addListener { obs, old, newVal ->
            tableView.columns.each { col -> col.sortable = newVal as boolean }
        }

        paginated.addListener { obs, old, newVal ->
            if (newVal as boolean) {
                enablePagination()
            } else {
                disablePagination()
            }
        }

        pageSize.addListener { obs, old, newVal ->
            if (getPaginated()) updatePage()
        }
    }

    private void applyFilter(String text) {
        if (!text) {
            filteredItems.setPredicate(null)
        } else {
            filteredItems.setPredicate { T item ->
                filterPredicate ? filterPredicate.call(item, text)
                                : item.toString().toLowerCase().contains(text.toLowerCase())
            }
        }
        if (getPaginated()) updatePage()
    }

    private void enablePagination() {
        sortedItems.comparatorProperty().unbind()
        tableView.setItems(pageItems)
        sortedItems.comparatorProperty().bind(tableView.comparatorProperty())

        paginationControl = new Pagination()
        paginationControl.currentPageIndex = 0
        paginationControl.currentPageIndexProperty().addListener { obs, old, newVal -> updatePage() }
        sortedItems.addListener({ ListChangeListener.Change c -> updatePage() } as ListChangeListener)

        bottom = paginationControl
        updatePage()
    }

    private void disablePagination() {
        tableView.setItems(sortedItems)
        bottom = null
        paginationControl = null
        pageItems.clear()
    }

    private void updatePage() {
        int page = paginationControl ? paginationControl.currentPageIndex : 0
        int ps = getPageSize()
        int fromIndex = page * ps
        int toIndex = Math.min(fromIndex + ps, sortedItems.size())
        pageItems.setAll(fromIndex < sortedItems.size() ? sortedItems.subList(fromIndex, toIndex) : [])
        if (paginationControl) {
            int count = (int) Math.ceil(sortedItems.size() / (double) ps)
            paginationControl.pageCount = Math.max(1, count)
        }
    }

    /** Set the backing data. */
    void setItems(ObservableList<T> items) {
        sourceItems.setAll(items)
        if (getPaginated()) updatePage()
    }

    ObservableList<T> getItems() { sourceItems }

    /** Add a column; respects current {@code sortable} setting. */
    void addColumn(TableColumn<T, ?> col) {
        col.sortable = getSortable()
        tableView.columns.add(col)
    }

    /** DSL synonym for {@link #addColumn(TableColumn)}. */
    void column(TableColumn<T, ?> col) { addColumn(col) }

    String getFilterText() { filterText.get() }
    void setFilterText(String text) { filterText.set(text) }
    StringProperty filterTextProperty() { filterText }

    boolean getSortable() { sortable.get() }
    void setSortable(boolean v) { sortable.set(v) }
    BooleanProperty sortableProperty() { sortable }

    boolean getPaginated() { paginated.get() }
    void setPaginated(boolean v) { paginated.set(v) }
    BooleanProperty paginatedProperty() { paginated }

    int getPageSize() { pageSize.get() }
    void setPageSize(int v) { pageSize.set(v) }
    IntegerProperty pageSizeProperty() { pageSize }

    /** Optional custom filter predicate: {@code { T item, String filterText -> boolean }} */
    void setFilterPredicate(Closure<Boolean> predicate) {
        this.filterPredicate = predicate
    }
}
