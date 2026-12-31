package groovyx.javafx.components.action

import groovyx.javafx.appsupport.Action
import groovyx.javafx.appsupport.KeyboardShortcutRegistry
import javafx.scene.Scene

/**
 * Looks actions up by id, and makes their accelerators work in every scene it is installed in,
 * whether or not a menu shows them.
 */
class ActionRegistry {
    private final Map<String, Action> actions = [:]
    private final KeyboardShortcutRegistry shortcuts = new KeyboardShortcutRegistry()

    void register(Action a) {
        if (!a.id) throw new IllegalArgumentException('An action needs an id to be registered')
        unregister(a.id)
        actions[a.id] = a
        shortcuts.register(a)
    }

    void unregister(String id) {
        def old = actions.remove(id)
        if (old) shortcuts.unregister(old)
    }

    Action get(String id) { actions[id] }
    Collection<Action> getActions() { actions.values().asUnmodifiable() }
    void fire(String id) { actions[id]?.fire() }

    void install(Scene scene) { shortcuts.install(scene) }
    void uninstall(Scene scene) { shortcuts.uninstall(scene) }
}
