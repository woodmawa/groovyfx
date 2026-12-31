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

import javafx.beans.value.ChangeListener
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
        // Listens rather than binds: CheckBox.fire() sets both properties itself, and a bound property refuses that
        private final ChangeListener<Boolean> itemListener = { obs, old, now -> showState() } as ChangeListener<Boolean>
        private CheckTreeItem<T> shownItem

        CheckTreeCell() {
            checkBox.onAction = { e ->
                shownItem?.setChecked(checkBox.selected)
                showState()
            }
        }

        private void showState() {
            if (shownItem == null) return
            checkBox.selected = shownItem.isChecked()
            checkBox.indeterminate = shownItem.isIndeterminate()
        }

        private void show(CheckTreeItem<T> item) {
            if (shownItem.is(item)) return
            if (shownItem != null) {
                shownItem.checkedProperty().removeListener(itemListener)
                shownItem.indeterminateProperty().removeListener(itemListener)
            }
            shownItem = item
            if (shownItem != null) {
                shownItem.checkedProperty().addListener(itemListener)
                shownItem.indeterminateProperty().addListener(itemListener)
                showState()
            }
        }

        @Override
        protected void updateItem(T item, boolean empty) {
            super.updateItem(item, empty)
            if (empty || item == null) {
                show(null)
                text = null
                graphic = null
                return
            }
            text = item.toString()
            TreeItem<T> treeItem = getTreeItem()
            if (treeItem instanceof CheckTreeItem) {
                show((CheckTreeItem<T>) treeItem)
                graphic = checkBox
            } else {
                show(null)
                graphic = null
            }
        }
    }
}
