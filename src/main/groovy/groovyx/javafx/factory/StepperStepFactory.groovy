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

import groovyx.javafx.components.StepperStep
import javafx.scene.Node

/**
 * Factory for a {@link StepperStep} within a {@code stepper} block.
 *
 * The first positional value (or {@code label} attribute) sets the step title.
 * DSL child nodes become the step's content.
 *
 * <pre>{@code
 * step(label: "Account") {
 *     vbox { label("Enter account details") }
 * }
 * }</pre>
 */
class StepperStepFactory extends AbstractFactory {

    @Override
    Object newInstance(FactoryBuilderSupport builder, Object name, Object value, Map attributes) {
        StepperStep step = new StepperStep()
        if (value instanceof String) {
            step.setLabel(value as String)
        }
        if (attributes.containsKey('label')) {
            step.setLabel(attributes.remove('label') as String)
        }
        if (attributes.containsKey('valid')) {
            step.setValid(attributes.remove('valid') as boolean)
        }
        return step
    }

    @Override
    void setChild(FactoryBuilderSupport builder, Object parent, Object child) {
        if (parent instanceof StepperStep && child instanceof Node) {
            ((StepperStep) parent).setContent((Node) child)
        }
    }

    @Override
    boolean isLeaf() { false }
}
