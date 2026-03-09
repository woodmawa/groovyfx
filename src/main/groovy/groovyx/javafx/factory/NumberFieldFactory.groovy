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

import groovyx.javafx.components.NumberField

/**
 * Factory for the {@link NumberField} component.
 *
 * Supported attributes: {@code value}, {@code min}, {@code max}, {@code decimalPlaces}.
 */
class NumberFieldFactory extends AbstractNodeFactory {

    NumberFieldFactory() {
        super(NumberField)
    }

    @Override
    Object newInstance(FactoryBuilderSupport builder, Object name, Object value, Map attributes) {
        NumberField field = new NumberField()
        if (attributes.containsKey('min'))           field.setMin(attributes.remove('min') as double)
        if (attributes.containsKey('max'))           field.setMax(attributes.remove('max') as double)
        if (attributes.containsKey('decimalPlaces')) field.setDecimalPlaces(attributes.remove('decimalPlaces') as int)
        if (value != null)                           field.setValue(value as double)
        return field
    }

    @Override
    boolean isLeaf() { true }
}
