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
package groovyx.javafx.factory

import groovyx.javafx.components.DataGrid
import javafx.scene.control.TableColumn

/**
 * Factory for the {@link DataGrid} component.
 *
 * Supported attributes: {@code items} (an ObservableList is followed live, any other collection is
 * copied), {@code filterText} and the grid's own properties such as {@code paginated}.
 * DSL children: {@code tableColumn}.
 */
class DataGridFactory extends AbstractNodeFactory {

    DataGridFactory() {
        super(DataGrid)
    }

    @Override
    Object newInstance(FactoryBuilderSupport builder, Object name, Object value, Map attributes) {
        DataGrid grid = new DataGrid()
        if (attributes.containsKey('items')) {
            def items = attributes.remove('items')
            if (items instanceof Collection) {
                grid.setItems(items)
            } else if (items != null) {
                throw new IllegalArgumentException("dataGrid items must be a collection, got: ${items.getClass().name}")
            }
        }
        if (attributes.containsKey('filterText')) {
            grid.setFilterText(attributes.remove('filterText') as String)
        }
        return grid
    }

    @Override
    void setChild(FactoryBuilderSupport builder, Object parent, Object child) {
        if (parent instanceof DataGrid && child instanceof TableColumn) {
            ((DataGrid) parent).addColumn((TableColumn) child)
        }
    }
}
