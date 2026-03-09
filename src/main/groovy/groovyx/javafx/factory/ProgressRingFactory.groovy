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

import groovyx.javafx.components.ProgressRing

/**
 * Factory for the {@link ProgressRing} component.
 *
 * Supported attributes:
 * <ul>
 *   <li>{@code progress} (double, -1.0 = indeterminate)</li>
 *   <li>{@code ringStyle} or {@code style} — {@code "ring"} or {@code "spinner"}</li>
 *   <li>{@code radius} (double, preferred radius)</li>
 * </ul>
 */
class ProgressRingFactory extends AbstractNodeFactory {

    ProgressRingFactory() {
        super(ProgressRing)
    }

    @Override
    Object newInstance(FactoryBuilderSupport builder, Object name, Object value, Map attributes) {
        ProgressRing ring = new ProgressRing()
        if (attributes.containsKey('progress')) {
            ring.setProgress(attributes.remove('progress') as double)
        }
        if (attributes.containsKey('ringStyle')) {
            ring.setRingStyle(attributes.remove('ringStyle') as String)
        }
        if (attributes.containsKey('style')) {
            // 'style' is a shorthand accepted by the DSL
            ring.setRingStyle(attributes.remove('style') as String)
        }
        if (attributes.containsKey('radius')) {
            ring.setRadius(attributes.remove('radius') as double)
        }
        return ring
    }

    @Override
    boolean isLeaf() { true }
}
