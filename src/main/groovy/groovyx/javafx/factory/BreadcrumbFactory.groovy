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

import groovyx.javafx.components.Breadcrumb
import groovyx.javafx.components.BreadcrumbItem

/**
 * Factory for the {@link Breadcrumb} control.
 *
 * Supported attributes: {@code separator} (default {@code ' / '}).
 * DSL children: {@link BreadcrumbItem} instances (use the {@code crumb} keyword).
 */
class BreadcrumbFactory extends AbstractNodeFactory {

    BreadcrumbFactory() {
        super(Breadcrumb)
    }

    @Override
    Object newInstance(FactoryBuilderSupport builder, Object name, Object value, Map attributes) {
        Breadcrumb bc = new Breadcrumb()
        if (attributes.containsKey('separator')) {
            bc.setSeparator(attributes.remove('separator') as String)
        }
        return bc
    }

    @Override
    void setChild(FactoryBuilderSupport builder, Object parent, Object child) {
        if (parent instanceof Breadcrumb && child instanceof BreadcrumbItem) {
            ((Breadcrumb) parent).addCrumb((BreadcrumbItem) child)
        }
    }
}
