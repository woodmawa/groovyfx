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
import javafx.beans.property.ObjectProperty
import javafx.beans.property.SimpleBooleanProperty
import javafx.beans.property.SimpleObjectProperty
import javafx.beans.property.SimpleStringProperty
import javafx.beans.property.StringProperty
import javafx.scene.AccessibleRole

import java.math.BigDecimal
import java.text.NumberFormat
import java.util.Currency
import java.util.Locale

/**
 * A currency-aware text field that extends {@link NumberField}.
 *
 * On focus-lost, the numeric value is formatted using the locale's currency
 * format (e.g. {@code £1,234.56}). On focus-gained, the raw numeric value is
 * shown for editing.
 *
 * <ul>
 *   <li>{@code currencyCode} — ISO 4217 code (default {@code "GBP"})</li>
 *   <li>{@code locale} — formatting locale (default {@code Locale.getDefault()})</li>
 *   <li>{@code showSymbol} — whether to prefix/suffix the currency symbol on display</li>
 *   <li>{@code typedValue} — the {@code BigDecimal} value (not String)</li>
 * </ul>
 *
 * Style class: {@code groovyfx-currency-field}
 */
class CurrencyField extends NumberField {

    private final StringProperty currencyCode = new SimpleStringProperty(this, 'currencyCode', 'GBP')
    private final ObjectProperty<Locale> locale = new SimpleObjectProperty<>(this, 'locale', Locale.getDefault())
    private final BooleanProperty showSymbol = new SimpleBooleanProperty(this, 'showSymbol', true)
    private final ObjectProperty<BigDecimal> typedValue = new SimpleObjectProperty<>(this, 'typedValue', BigDecimal.ZERO)

    /** The last text this field formatted for display, e.g. {@code £1,234.56}. */
    private String formattedText

    CurrencyField() {
        setAccessibleRole(AccessibleRole.TEXT_FIELD)
        styleClass.add('groovyfx-currency-field')

        focusedProperty().addListener { obs, wasFocused, isFocused ->
            if (!isFocused) {
                formatDisplay()
            } else {
                // Show raw numeric value for editing
                setText(getTypedValue().toPlainString())
            }
        }
    }

    @Override
    protected BigDecimal parse(String text) {
        text != null && text == formattedText ? getTypedValue() : super.parse(text)
    }

    private void formatDisplay() {
        try {
            BigDecimal val = new BigDecimal(getText().replaceAll(/[^\d.\-]/, ''))
            typedValue.set(val)
            if (getShowSymbol()) {
                NumberFormat fmt = NumberFormat.getCurrencyInstance(getLocale())
                fmt.currency = Currency.getInstance(getCurrencyCode())
                formattedText = fmt.format(val)
                setText(formattedText)
            }
        } catch (Exception ignored) {
            // leave display unchanged on parse error
        }
    }

    BigDecimal getTypedValue() { typedValue.get() }
    void setTypedValue(BigDecimal v) {
        typedValue.set(v)
        setValue(v.doubleValue())
        setText(v.toPlainString())
    }
    ObjectProperty<BigDecimal> typedValueProperty() { typedValue }

    String getCurrencyCode() { currencyCode.get() }
    void setCurrencyCode(String v) { currencyCode.set(v) }
    StringProperty currencyCodeProperty() { currencyCode }

    Locale getLocale() { locale.get() }
    void setLocale(Locale v) { locale.set(v) }
    ObjectProperty<Locale> localeProperty() { locale }

    boolean getShowSymbol() { showSymbol.get() }
    void setShowSymbol(boolean v) { showSymbol.set(v) }
    BooleanProperty showSymbolProperty() { showSymbol }
}
