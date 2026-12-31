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
package groovyx.javafx.appsupport

import javafx.event.ActionEvent
import javafx.event.EventHandler
import javafx.scene.Scene
import javafx.scene.input.KeyCombination
import javafx.scene.input.KeyEvent

/**
 * A global keyboard shortcut registry that installs a single {@code EventFilter}
 * on a {@code Scene} so shortcuts fire regardless of focus.
 *
 * <pre>{@code
 * def registry = keyboardShortcutRegistry {
 *     shortcut(keys: "Ctrl+S",       action: { save() })
 *     shortcut(keys: "Ctrl+Z",       action: { undo() })
 *     shortcut(keys: "Ctrl+Shift+Z", action: { redo() })
 *     shortcut(keys: "F5",           action: { refresh() })
 *     shortcut(saveAction)           // an fxaction, using its own accelerator
 * }
 * registry.install(scene)
 * }</pre>
 */
class KeyboardShortcutRegistry {

    private final Map<KeyCombination, Closure> shortcuts = new LinkedHashMap<>()
    private final List<Action> actions = []
    private final List<Scene> installedScenes = []

    private final EventHandler<KeyEvent> handler = { KeyEvent e ->
        // copies, because a shortcut may register or remove others
        new LinkedHashMap<>(shortcuts).each { KeyCombination kc, Closure action ->
            if (kc.match(e)) {
                action.call(e)
                e.consume()
            }
        }
        new ArrayList<>(actions).each { Action action ->
            if (action.enabled && action.accelerator?.match(e)) {
                action.fire(new ActionEvent(e.source, e.target))
                e.consume()
            }
        }
    } as EventHandler<KeyEvent>

    /** Register a shortcut by string key combination (e.g. {@code "Ctrl+S"}). */
    void register(String keys, Closure action) {
        register(KeyCombination.valueOf(keys), action)
    }

    /** Register a shortcut by {@code KeyCombination}. */
    void register(KeyCombination kc, Closure action) {
        shortcuts.put(kc, action)
    }

    /**
     * Fire the action when its accelerator is pressed. The accelerator is read at that moment, so
     * it can be changed later, and a disabled action leaves the key press alone.
     */
    void register(Action action) {
        if (!actions.contains(action)) actions.add(action)
    }

    /** Stop listening for an action's accelerator. */
    void unregister(Action action) { actions.remove(action) }

    /** The registered actions. */
    List<Action> getActions() { Collections.unmodifiableList(actions) }

    /** Remove a shortcut by {@code KeyCombination}. */
    void unregister(KeyCombination kc) {
        shortcuts.remove(kc)
    }

    /** Remove a shortcut by string key combination. */
    void unregister(String keys) {
        unregister(KeyCombination.valueOf(keys))
    }

    /** Attach the global event filter to the given scene. */
    void install(Scene scene) {
        if (!installedScenes.contains(scene)) {
            scene.addEventFilter(KeyEvent.KEY_PRESSED, handler)
            installedScenes.add(scene)
        }
    }

    /** Remove the event filter from the given scene. */
    void uninstall(Scene scene) {
        scene.removeEventFilter(KeyEvent.KEY_PRESSED, handler)
        installedScenes.remove(scene)
    }

    /** Read-only view of registered shortcuts. */
    Map<KeyCombination, Closure> getShortcuts() {
        Collections.unmodifiableMap(shortcuts)
    }
}
