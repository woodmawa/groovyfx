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

import groovyx.javafx.components.CurrencyField

import java.util.Locale

/**
 * Factory for the {@link CurrencyField} component.
 *
 * Supported attributes: {@code currencyCode}, {@code locale}, {@code showSymbol},
 * {@code min}, {@code max}. Positional value sets the initial {@code BigDecimal} value.
 */
class CurrencyFieldFactory extends AbstractNodeFactory {

    CurrencyFieldFactory() {
        super(CurrencyField)
    }

    @Override
    Object newInstance(FactoryBuilderSupport builder, Object name, Object value, Map attributes) {
        CurrencyField field = new CurrencyField()
        if (attributes.containsKey('currencyCode')) {
            field.setCurrencyCode(attributes.remove('currencyCode') as String)
        }
        if (attributes.containsKey('locale')) {
            field.setLocale(attributes.remove('locale') as Locale)
        }
        if (attributes.containsKey('showSymbol')) {
            field.setShowSymbol(attributes.remove('showSymbol') as boolean)
        }
        if (attributes.containsKey('min')) {
            field.setMin(attributes.remove('min') as double)
        }
        if (attributes.containsKey('max')) {
            field.setMax(attributes.remove('max') as double)
        }
        if (value != null) {
            field.setTypedValue(new BigDecimal(value.toString()))
        }
        return field
    }

    @Override
    boolean isLeaf() { true }
}
