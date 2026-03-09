package groovyx.javafx

import groovyx.javafx.components.MaskedField
import spock.lang.Specification

class MaskedFieldSpec extends Specification {

    def "MaskedField has correct style class"() {
        when:
        def field = new MaskedField()

        then:
        field.styleClass.contains('groovyfx-masked-field')
    }

    def "setting mask fills text with template"() {
        given:
        def field = new MaskedField()

        when:
        field.setMask('##/##/####')

        then:
        field.text == '__/__/____'
    }

    def "mask with letters uses underscore placeholders for A positions"() {
        given:
        def field = new MaskedField()

        when:
        field.setMask('AA-##')

        then:
        field.text == '__-__'
    }

    def "literal characters preserved in template"() {
        given:
        def field = new MaskedField()

        when:
        field.setMask('(###) ###-####')

        then:
        field.text == '(___) ___-____'
    }

    def "mask property roundtrip"() {
        given:
        def field = new MaskedField()

        when:
        field.setMask('***')

        then:
        field.getMask() == '***'
    }

    def "constructor with mask arg sets mask"() {
        when:
        def field = new MaskedField('##:##')

        then:
        field.getMask() == '##:##'
        field.text == '__:__'
    }
}
