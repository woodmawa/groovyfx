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
import groovyx.javafx.appsupport.KeyboardShortcutRegistry

/**
 * Factory for {@link KeyboardShortcutRegistry}.
 *
 * DSL children produced by {@code shortcut(keys: "Ctrl+S", action: { ... })} are
 * received as {@code Map} instances and registered on the registry.
 *
 * <pre>{@code
 * def registry = keyboardShortcutRegistry {
 *     shortcut(keys: "Ctrl+S", action: { save() })
 *     shortcut(keys: "Ctrl+Z", action: { undo() })
 * }
 * registry.install(scene)
 * }</pre>
 */
class KeyboardShortcutRegistryFactory extends AbstractFactory {

    @Override
    Object newInstance(FactoryBuilderSupport builder, Object name, Object value, Map attributes) {
        return new KeyboardShortcutRegistry()
    }

    @Override
    void setChild(FactoryBuilderSupport builder, Object parent, Object child) {
        if (parent instanceof KeyboardShortcutRegistry && child instanceof Action) {
            parent.register((Action) child)
        } else if (parent instanceof KeyboardShortcutRegistry && child instanceof Map) {
            String keys = child.get('keys') as String
            Closure action = child.get('action') as Closure
            if (keys && action) {
                ((KeyboardShortcutRegistry) parent).register(keys, action)
            }
        }
    }

    @Override
    boolean isLeaf() { false }
}
