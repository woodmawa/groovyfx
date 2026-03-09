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

import groovyx.javafx.components.CheckTreeItem
import groovy.util.AbstractFactory

/**
 * Factory for {@link CheckTreeItem} — a tree item with tri-state checkbox.
 *
 * DSL usage: {@code checkTreeItem('Label', checked: true)}
 * Children (also checkTreeItem) are added to the item's children list.
 */
class CheckTreeItemFactory extends AbstractFactory {

    @Override
    Object newInstance(FactoryBuilderSupport builder, Object name, Object value, Map attributes) {
        CheckTreeItem item = new CheckTreeItem(value)
        if (attributes.containsKey('checked')) {
            item.setChecked(attributes.remove('checked') as boolean)
        }
        return item
    }

    @Override
    void setChild(FactoryBuilderSupport builder, Object parent, Object child) {
        if (parent instanceof CheckTreeItem && child instanceof CheckTreeItem) {
            ((CheckTreeItem) parent).children.add((CheckTreeItem) child)
        }
    }

    @Override
    boolean isLeaf() { false }
}
