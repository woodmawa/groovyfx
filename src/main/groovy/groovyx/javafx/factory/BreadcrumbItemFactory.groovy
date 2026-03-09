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

import groovyx.javafx.components.BreadcrumbItem
import groovy.util.AbstractFactory

/**
 * Factory for {@link BreadcrumbItem} — a single crumb in a {@code breadcrumb} control.
 *
 * DSL usage:
 * <pre>
 *   breadcrumb {
 *       crumb('Home', onAction: { ... })
 *       crumb('Products')
 *   }
 * </pre>
 */
class BreadcrumbItemFactory extends AbstractFactory {

    @Override
    Object newInstance(FactoryBuilderSupport builder, Object name, Object value, Map attributes) {
        BreadcrumbItem item = new BreadcrumbItem()
        if (value)                              item.label = value.toString()
        if (attributes.containsKey('label'))    item.label = attributes.remove('label') as String
        if (attributes.containsKey('onAction')) item.onAction = attributes.remove('onAction') as Closure
        return item
    }

    @Override
    boolean isLeaf() { true }
}
