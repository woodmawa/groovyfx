package groovyx.javafx

import groovyx.javafx.components.CurrencyField
import spock.lang.Specification

import java.math.BigDecimal
import java.util.Locale

class CurrencyFieldSpec extends Specification {

    def "CurrencyField has correct style class"() {
        when:
        def field = new CurrencyField()

        then:
        field.styleClass.contains('groovyfx-currency-field')
    }

    def "CurrencyField also has NumberField style class"() {
        when:
        def field = new CurrencyField()

        then:
        field.styleClass.contains('groovyfx-number-field')
    }

    def "default currency code is GBP"() {
        when:
        def field = new CurrencyField()

        then:
        field.currencyCode == 'GBP'
    }

    def "setCurrencyCode changes currency code"() {
        given:
        def field = new CurrencyField()

        when:
        field.setCurrencyCode('USD')

        then:
        field.currencyCode == 'USD'
    }

    def "setTypedValue sets both typed and numeric value"() {
        given:
        def field = new CurrencyField()

        when:
        field.setTypedValue(new BigDecimal('1234.56'))

        then:
        field.typedValue == new BigDecimal('1234.56')
        field.value == 1234.56d
    }

    def "default locale is system locale"() {
        when:
        def field = new CurrencyField()

        then:
        field.locale == Locale.getDefault()
    }

    def "showSymbol defaults to true"() {
        when:
        def field = new CurrencyField()

        then:
        field.showSymbol == true
    }

    def "setShowSymbol false disables symbol display"() {
        given:
        def field = new CurrencyField()

        when:
        field.setShowSymbol(false)

        then:
        field.showSymbol == false
    }

    def "CurrencyField extends NumberField"() {
        when:
        def field = new CurrencyField()

        then:
        field instanceof groovyx.javafx.components.NumberField
    }
}
