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
import javafx.beans.property.SimpleBooleanProperty
import javafx.scene.control.TreeItem

/**
 * A {@link TreeItem} with tri-state checkbox behaviour.
 *
 * States:
 * <ul>
 *   <li>{@code checked=true, indeterminate=false} — fully checked</li>
 *   <li>{@code checked=false, indeterminate=false} — unchecked</li>
 *   <li>{@code checked=false, indeterminate=true} — partially checked (some children selected)</li>
 * </ul>
 *
 * Checking/unchecking an item cascades to all children, and propagates the
 * indeterminate state upwards to parent items.
 */
class CheckTreeItem<T> extends TreeItem<T> {

    private final BooleanProperty checked       = new SimpleBooleanProperty(this, 'checked', false)
    private final BooleanProperty indeterminate = new SimpleBooleanProperty(this, 'indeterminate', false)
    private boolean updating = false

    CheckTreeItem() { init() }
    CheckTreeItem(T value) { super(value); init() }

    private void init() {
        checked.addListener { obs, old, newVal ->
            if (!updating) {
                cascadeToChildren(newVal)
                propagateToParent()
            }
        }
    }

    private void cascadeToChildren(boolean state) {
        for (TreeItem<T> child : children) {
            if (child instanceof CheckTreeItem) {
                ((CheckTreeItem<T>) child).setCheckedSilently(state)
            }
        }
    }

    private void setCheckedSilently(boolean state) {
        updating = true
        try {
            checked.set(state)
            indeterminate.set(false)
            cascadeToChildren(state)
        } finally {
            updating = false
        }
        propagateToParent()
    }

    private void propagateToParent() {
        // getParent(), not parent: the bare name resolves to TreeItem's private property wrapper field
        TreeItem<T> p = getParent()
        if (p instanceof CheckTreeItem) {
            ((CheckTreeItem<T>) p).updateFromChildren()
        }
    }

    void updateFromChildren() {
        if (children.isEmpty()) return
        int checkedCount = 0
        int indeterminateCount = 0
        for (TreeItem<T> child : children) {
            if (child instanceof CheckTreeItem) {
                CheckTreeItem<T> ci = (CheckTreeItem<T>) child
                if (ci.isChecked()) checkedCount++
                else if (ci.isIndeterminate()) indeterminateCount++
            }
        }
        updating = true
        try {
            if (checkedCount == children.size()) {
                checked.set(true)
                indeterminate.set(false)
            } else if (checkedCount > 0 || indeterminateCount > 0) {
                checked.set(false)
                indeterminate.set(true)
            } else {
                checked.set(false)
                indeterminate.set(false)
            }
        } finally {
            updating = false
        }
        propagateToParent()
    }

    boolean isChecked() { checked.get() }
    void setChecked(boolean v) { checked.set(v) }
    BooleanProperty checkedProperty() { checked }

    boolean isIndeterminate() { indeterminate.get() }
    void setIndeterminate(boolean v) { indeterminate.set(v) }
    BooleanProperty indeterminateProperty() { indeterminate }
}
