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

/**
 * A text field that accepts only numeric input, with optional min/max bounds and
 * configurable decimal places.
 *
 * Applies the {@code :invalid} CSS pseudo-class when the text cannot be parsed or
 * is outside [min, max].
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
    }

    private void validate(String text) {
        try {
            double d = Double.parseDouble(text)
            boolean inRange = d >= getMin() && d <= getMax()
            pseudoClassStateChanged(INVALID, !inRange)
            if (inRange) value.set(d)
        } catch (NumberFormatException ignored) {
            pseudoClassStateChanged(INVALID, true)
        }
    }

    double getValue() { value.get() }
    void setValue(double v) {
        value.set(v)
        setText(String.valueOf(v))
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
