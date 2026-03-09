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

import groovyx.javafx.components.Stepper
import groovyx.javafx.components.StepperStep

/**
 * Factory for the {@link Stepper} component.
 *
 * Supported attributes: {@code linear} (boolean), {@code onComplete} (Closure).
 * DSL children: {@code step} elements (routed via {@link StepperStepFactory}).
 */
class StepperFactory extends AbstractNodeFactory {

    StepperFactory() {
        super(Stepper)
    }

    @Override
    Object newInstance(FactoryBuilderSupport builder, Object name, Object value, Map attributes) {
        Stepper stepper = new Stepper()
        if (attributes.containsKey('linear')) {
            stepper.setLinear(attributes.remove('linear') as boolean)
        }
        if (attributes.containsKey('onComplete')) {
            stepper.setOnComplete(attributes.remove('onComplete') as Closure)
        }
        return stepper
    }

    @Override
    void setChild(FactoryBuilderSupport builder, Object parent, Object child) {
        if (parent instanceof Stepper && child instanceof StepperStep) {
            ((Stepper) parent).addStep((StepperStep) child)
        } else {
            super.setChild(builder, parent, child)
        }
    }
}
