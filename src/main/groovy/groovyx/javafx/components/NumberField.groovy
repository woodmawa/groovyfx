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

import javafx.beans.property.DoubleProperty
import javafx.beans.property.IntegerProperty
import javafx.beans.property.SimpleDoubleProperty
import javafx.beans.property.SimpleIntegerProperty
import javafx.css.PseudoClass
import javafx.scene.control.TextField

import java.math.RoundingMode

/**
 * A text field that accepts only numeric input, with optional min/max bounds and
 * configurable decimal places.
 *
 * Applies the {@code :invalid} CSS pseudo-class when the text cannot be parsed, is
 * outside [min, max] or has more than {@code decimalPlaces} decimals. A value set in
 * code is rounded to {@code decimalPlaces} instead; a negative setting means no limit.
 *
 * Style class: {@code groovyfx-number-field}
 */
class NumberField extends TextField {

    static final PseudoClass INVALID = PseudoClass.getPseudoClass('invalid')

    private final DoubleProperty value = new SimpleDoubleProperty(this, 'value', 0.0)
    private final DoubleProperty min   = new SimpleDoubleProperty(this, 'min', -Double.MAX_VALUE)
    private final DoubleProperty max   = new SimpleDoubleProperty(this, 'max', Double.MAX_VALUE)
    private final IntegerProperty decimalPlaces = new SimpleIntegerProperty(this, 'decimalPlaces', 2)

    NumberField() {
        styleClass.add('groovyfx-number-field')
        setText('0')
        textProperty().addListener { obs, oldVal, newVal -> validate(newVal) }
        [min, max, decimalPlaces].each { limit ->
            limit.addListener { obs, oldVal, newVal -> validate(getText()) }
        }
        value.addListener { obs, oldVal, newVal ->
            // set through the property (e.g. a binding) rather than by typing
            if (parse(getText())?.doubleValue() != newVal) setText(plainText(newVal as double))
        }
    }

    protected void validate(String text) {
        BigDecimal number = parse(text)
        boolean valid = number != null && number >= getMin() && number <= getMax() && fits(number)
        pseudoClassStateChanged(INVALID, !valid)
        if (valid) value.set(number.doubleValue())
    }

    /** The number the text stands for, or null when it isn't one. */
    protected BigDecimal parse(String text) {
        try {
            return new BigDecimal(text?.trim() ?: '')
        } catch (NumberFormatException ignored) {
            return null
        }
    }

    private boolean fits(BigDecimal number) {
        getDecimalPlaces() < 0 || number.stripTrailingZeros().scale() <= getDecimalPlaces()
    }

    private String plainText(double v) {
        if (Double.isNaN(v) || Double.isInfinite(v)) return String.valueOf(v)
        BigDecimal number = BigDecimal.valueOf(v)
        int places = getDecimalPlaces()
        if (places < 0) return number.stripTrailingZeros().toPlainString()
        (number.scale() <= places ? number : number.setScale(places, RoundingMode.HALF_UP)).toPlainString()
    }

    double getValue() { value.get() }
    void setValue(double v) {
        String shown = plainText(v)
        value.set(Double.parseDouble(shown))
        setText(shown)
    }
    DoubleProperty valueProperty() { value }

    double getMin() { min.get() }
    void setMin(double v) { min.set(v) }
    DoubleProperty minProperty() { min }

    double getMax() { max.get() }
    void setMax(double v) { max.set(v) }
    DoubleProperty maxProperty() { max }

    int getDecimalPlaces() { decimalPlaces.get() }
    void setDecimalPlaces(int v) { decimalPlaces.set(v) }
    IntegerProperty decimalPlacesProperty() { decimalPlaces }
}
