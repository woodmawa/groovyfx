package groovyx.javafx

import groovyx.javafx.appsupport.KeyboardShortcutRegistry
import javafx.scene.input.KeyCombination
import spock.lang.Specification

class KeyboardShortcutRegistrySpec extends Specification {

    def "registry starts empty"() {
        when:
        def registry = new KeyboardShortcutRegistry()

        then:
        registry.shortcuts.isEmpty()
    }

    def "register by string key adds shortcut"() {
        given:
        def registry = new KeyboardShortcutRegistry()
        def executed = false

        when:
        registry.register("Ctrl+S") { executed = true }

        then:
        registry.shortcuts.size() == 1
    }

    def "register by KeyCombination adds shortcut"() {
        given:
        def registry = new KeyboardShortcutRegistry()
        def kc = KeyCombination.valueOf("Ctrl+Z")

        when:
        registry.register(kc) { }

        then:
        registry.shortcuts.size() == 1
        registry.shortcuts.containsKey(kc)
    }

    def "unregister by string removes shortcut"() {
        given:
        def registry = new KeyboardShortcutRegistry()
        registry.register("Ctrl+S") { }

        when:
        registry.unregister("Ctrl+S")

        then:
        registry.shortcuts.isEmpty()
    }

    def "unregister by KeyCombination removes shortcut"() {
        given:
        def registry = new KeyboardShortcutRegistry()
        def kc = KeyCombination.valueOf("F5")
        registry.register(kc) { }

        when:
        registry.unregister(kc)

        then:
        registry.shortcuts.isEmpty()
    }

    def "multiple shortcuts can be registered"() {
        given:
        def registry = new KeyboardShortcutRegistry()

        when:
        registry.register("Ctrl+S") { }
        registry.register("Ctrl+Z") { }
        registry.register("Ctrl+Shift+Z") { }

        then:
        registry.shortcuts.size() == 3
    }

    def "shortcuts map is unmodifiable"() {
        given:
        def registry = new KeyboardShortcutRegistry()
        registry.register("Ctrl+S") { }

        when:
        registry.shortcuts.put(KeyCombination.valueOf("F1"), {})

        then:
        thrown(UnsupportedOperationException)
    }
}
