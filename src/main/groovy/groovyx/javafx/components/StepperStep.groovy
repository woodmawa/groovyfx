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
import javafx.beans.property.SimpleStringProperty
import javafx.beans.property.StringProperty
import javafx.scene.Node

/**
 * A single step in a {@link Stepper} wizard.
 *
 * Properties:
 * <ul>
 *   <li>{@code label} — the step title shown in the header indicator</li>
 *   <li>{@code valid} — when {@code false} and {@code Stepper.linear=true}, blocks {@code next()}</li>
 *   <li>{@code content} — the {@code Node} displayed in the step content area</li>
 * </ul>
 */
class StepperStep {

    private final StringProperty label = new SimpleStringProperty(this, 'label', '')
    private final BooleanProperty valid = new SimpleBooleanProperty(this, 'valid', true)
    private Node content

    StepperStep() {}

    StepperStep(String label) {
        setLabel(label)
    }

    String getLabel() { label.get() }
    void setLabel(String v) { label.set(v) }
    StringProperty labelProperty() { label }

    boolean getValid() { valid.get() }
    void setValid(boolean v) { valid.set(v) }
    BooleanProperty validProperty() { valid }

    Node getContent() { content }
    void setContent(Node node) { content = node }
}
