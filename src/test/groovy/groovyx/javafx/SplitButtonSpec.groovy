package groovyx.javafx

import groovyx.javafx.components.SplitButton
import javafx.scene.control.MenuItem
import spock.lang.Specification

class SplitButtonSpec extends Specification {

    def "SplitButton has correct style class"() {
        when:
        def btn = new SplitButton('Save')

        then:
        btn.styleClass.contains('groovyfx-split-button')
        btn.text == 'Save'
    }

    def "addMenuItem appends a menu item"() {
        given:
        def btn = new SplitButton('Save')
        boolean fired = false

        when:
        btn.addMenuItem('Save As') { fired = true }

        then:
        btn.items.size() == 1
        btn.items[0].text == 'Save As'
    }

    def "multiple menu items accumulate"() {
        given:
        def btn = new SplitButton()

        when:
        btn.addMenuItem('Option A') {}
        btn.addMenuItem('Option B') {}

        then:
        btn.items.size() == 2
        btn.items[0].text == 'Option A'
        btn.items[1].text == 'Option B'
    }

    def "no-arg constructor creates button with empty text"() {
        when:
        def btn = new SplitButton()

        then:
        btn.text == '' || btn.text == null
        btn.items.isEmpty()
    }
}
