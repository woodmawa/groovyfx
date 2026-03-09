package groovyx.javafx

import groovyx.javafx.components.CommandBar
import javafx.scene.control.Button
import javafx.scene.control.Separator
import spock.lang.Specification

class CommandBarSpec extends Specification {

    def "CommandBar has correct style class"() {
        when:
        def bar = new CommandBar()

        then:
        bar.styleClass.contains('groovyfx-command-bar')
    }

    def "addAction creates a button and adds it to items"() {
        given:
        def bar = new CommandBar()
        boolean fired = false

        when:
        def btn = bar.addAction('Save') { fired = true }

        then:
        bar.items.size() == 1
        bar.items[0] instanceof Button
        btn.text == 'Save'
    }

    def "addSeparator adds a Separator to items"() {
        given:
        def bar = new CommandBar()

        when:
        bar.addSeparator()

        then:
        bar.items.size() == 1
        bar.items[0] instanceof Separator
    }

    def "addChild appends a node"() {
        given:
        def bar = new CommandBar()
        def btn = new Button('X')

        when:
        bar.addChild(btn)

        then:
        bar.items.contains(btn)
    }

    def "multiple items accumulate in order"() {
        given:
        def bar = new CommandBar()

        when:
        bar.addAction('A') {}
        bar.addSeparator()
        bar.addAction('B') {}

        then:
        bar.items.size() == 3
        (bar.items[0] as Button).text == 'A'
        bar.items[1] instanceof Separator
        (bar.items[2] as Button).text == 'B'
    }
}
