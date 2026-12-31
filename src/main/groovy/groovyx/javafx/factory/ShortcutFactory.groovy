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

import groovyx.javafx.appsupport.Action

/**
 * Factory for {@code shortcut} child elements within a {@code keyboardShortcutRegistry} block.
 *
 * Returns a {@code Map} with {@code keys} and {@code action} entries.
 * The {@link KeyboardShortcutRegistryFactory#setChild} method picks these up and registers them.
 *
 * <pre>{@code
 * shortcut(keys: "Ctrl+S", action: { save() })
 * }</pre>
 */
class ShortcutFactory extends AbstractFactory {

    @Override
    Object newInstance(FactoryBuilderSupport builder, Object name, Object value, Map attributes) {
        if (value instanceof Action) return value
        String keys   = attributes.remove('keys') as String
        Closure action = attributes.remove('action') as Closure
        return ([keys: keys, action: action] as Map<String, Object>)
    }

    @Override
    boolean isLeaf() { true }
}
