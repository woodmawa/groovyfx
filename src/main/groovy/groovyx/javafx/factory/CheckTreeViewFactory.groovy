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
import groovyx.javafx.components.CheckTreeView

/**
 * Factory for the {@link CheckTreeView} component.
 *
 * The first {@link CheckTreeItem} child becomes the root. Additional children
 * are added to the root's children list.
 */
class CheckTreeViewFactory extends AbstractNodeFactory {

    CheckTreeViewFactory() {
        super(CheckTreeView)
    }

    @Override
    Object newInstance(FactoryBuilderSupport builder, Object name, Object value, Map attributes) {
        new CheckTreeView()
    }

    @Override
    void setChild(FactoryBuilderSupport builder, Object parent, Object child) {
        if (parent instanceof CheckTreeView && child instanceof CheckTreeItem) {
            CheckTreeView tv = (CheckTreeView) parent
            if (tv.root == null) {
                tv.root = (CheckTreeItem) child
            } else {
                tv.root.children.add((CheckTreeItem) child)
            }
        }
    }
}
