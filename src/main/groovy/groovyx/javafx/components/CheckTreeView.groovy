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

import javafx.collections.FXCollections
import javafx.collections.ObservableList
import javafx.scene.control.CheckBox
import javafx.scene.control.TreeCell
import javafx.scene.control.TreeItem
import javafx.scene.control.TreeView

/**
 * A tree view where each node has a tri-state checkbox.
 *
 * Each item in the tree is a {@link CheckTreeItem}. Checking a parent cascades
 * to its children; children update the parent's indeterminate state.
 *
 * Style class: {@code groovyfx-check-tree-view}
 */
class CheckTreeView<T> extends TreeView<T> {

    CheckTreeView() {
        styleClass.add('groovyfx-check-tree-view')
        cellFactory = { tv -> new CheckTreeCell<T>() }
    }

    CheckTreeView(CheckTreeItem<T> root) {
        this()
        setRoot(root)
    }

    /** Returns all currently-checked leaf and non-leaf values. */
    ObservableList<T> getCheckedItems() {
        ObservableList<T> result = FXCollections.observableArrayList()
        collectChecked(getRoot(), result)
        result
    }

    private void collectChecked(TreeItem<T> node, ObservableList<T> acc) {
        if (node == null) return
        if (node instanceof CheckTreeItem && ((CheckTreeItem<T>) node).isChecked()) {
            acc.add(node.getValue())
        }
        for (TreeItem<T> child : node.children) {
            collectChecked(child, acc)
        }
    }

    // --- Inner cell class ---
    static class CheckTreeCell<T> extends TreeCell<T> {
        private final CheckBox checkBox = new CheckBox()

        CheckTreeCell() {
            checkBox.onAction = { e ->
                TreeItem<T> item = treeItem
                if (item instanceof CheckTreeItem) {
                    ((CheckTreeItem<T>) item).setChecked(checkBox.selected)
                }
            }
        }

        @Override
        protected void updateItem(T item, boolean empty) {
            super.updateItem(item, empty)
            if (empty || item == null) {
                text = null
                graphic = null
                return
            }
            text = item.toString()
            TreeItem<T> treeItem = getTreeItem()
            if (treeItem instanceof CheckTreeItem) {
                CheckTreeItem<T> cti = (CheckTreeItem<T>) treeItem
                checkBox.selectedProperty().unbind()
                checkBox.indeterminateProperty().unbind()
                checkBox.selectedProperty().bind(cti.checkedProperty())
                checkBox.indeterminateProperty().bind(cti.indeterminateProperty())
                graphic = checkBox
            }
        }
    }
}
