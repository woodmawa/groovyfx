package groovyx.javafx

import groovyx.javafx.components.NumberField
import spock.lang.Specification

class NumberFieldSpec extends Specification {

    def "NumberField has correct style class"() {
        when:
        def field = new NumberField()

        then:
        field.styleClass.contains('groovyfx-number-field')
    }

    def "default value is 0"() {
        when:
        def field = new NumberField()

        then:
        field.value == 0.0d
    }

    def "setValue updates text"() {
        given:
        def field = new NumberField()

        when:
        field.setValue(42.0)

        then:
        field.text == '42.0'
        field.value == 42.0d
    }

    def "min and max properties are settable"() {
        given:
        def field = new NumberField()

        when:
        field.setMin(0.0)
        field.setMax(100.0)

        then:
        field.min == 0.0d
        field.max == 100.0d
    }

    def "invalid pseudo-class applied for non-numeric text"() {
        given:
        def field = new NumberField()

        when:
        field.setText('not-a-number')

        then:
        field.getPseudoClassStates().any { it.pseudoClassName == 'invalid' }
    }

    def "valid numeric input clears invalid state"() {
        given:
        def field = new NumberField()
        field.setText('bad')

        when:
        field.setText('3.14')

        then:
        !field.getPseudoClassStates().any { it.pseudoClassName == 'invalid' }
    }

    def "decimalPlaces property is settable"() {
        given:
        def field = new NumberField()

        when:
        field.setDecimalPlaces(4)

        then:
        field.decimalPlaces == 4
    }
}
