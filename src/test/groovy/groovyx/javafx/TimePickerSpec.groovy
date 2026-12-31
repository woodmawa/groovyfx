package groovyx.javafx

import groovyx.javafx.components.DateTimePicker
import groovyx.javafx.components.TimePicker
import groovyx.javafx.test.FxTestSupport
import spock.lang.Specification

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

class TimePickerSpec extends Specification {

    def setupSpec() { GroovyFX.initJavaFX() }

    private static onFx(Closure work) { FxTestSupport.runFx(work) }

    private static boolean isInvalid(node) { node.pseudoClassStates*.pseudoClassName.contains('invalid') }

    def "understands the ways people type a time"() {
        expect:
        onFx { new TimePicker(locale: Locale.UK).parse(text) } == expected

        where:
        text       || expected
        '9:30'     || LocalTime.of(9, 30)
        '09:30'    || LocalTime.of(9, 30)
        '930'      || LocalTime.of(9, 30)
        '1730'     || LocalTime.of(17, 30)
        '9'        || LocalTime.of(9, 0)
        '9:30 pm'  || LocalTime.of(21, 30)
        '9pm'      || LocalTime.of(21, 0)
        '25:00'    || null
        'soon'     || null
        ''         || null
    }

    def "shows the time as the locale does, unless told otherwise"() {
        expect:
        onFx { new TimePicker([locale: locale] + extra).format(LocalTime.of(17, 5)) } == shown

        where:
        locale    | extra           || shown
        Locale.UK | [:]             || '17:05'
        Locale.US | [:]             || '5:05 PM'
        Locale.US | [hour24: true]  || '17:05'
    }

    def "the list runs from min to max in steps"() {
        expect:
        onFx { new SceneGraphBuilder().timePicker(min: '09:00', max: '10:00', minuteStep: 20) }.items ==
                [LocalTime.of(9, 0), LocalTime.of(9, 20), LocalTime.of(9, 40), LocalTime.of(10, 0)]
    }

    def "a value between the steps is kept"() {
        expect:
        onFx {
            def picker = new SceneGraphBuilder().timePicker(value: '09:07')
            picker.minuteStep = 15
            picker.value
        } == LocalTime.of(9, 7)
    }

    def "typed text is checked as it changes, and a wrong time does not become the value"() {
        when:
        def seen = onFx {
            def picker = new SceneGraphBuilder().timePicker(value: '09:00', min: '08:00', max: '18:00', locale: Locale.UK)
            ['10:15', '19:00', 'soon', '11:00'].collect {
                picker.editor.text = it
                picker.commitValue()
                [isInvalid(picker), picker.value]
            }
        }

        then:
        seen == [[false, LocalTime.of(10, 15)], [true, LocalTime.of(10, 15)], [true, LocalTime.of(10, 15)], [false, LocalTime.of(11, 0)]]
    }

    def "a date and time has a value once both halves are there"() {
        when:
        def seen = onFx {
            def picker = new DateTimePicker()
            picker.datePicker.value = LocalDate.of(2027, 1, 31)
            def half = picker.value
            picker.timePicker.value = LocalTime.of(9, 30)
            def whole = picker.value
            picker.value = LocalDateTime.of(2027, 2, 1, 8, 0)
            [half, whole, picker.datePicker.value, picker.timePicker.value]
        }

        then:
        seen == [null, LocalDateTime.of(2027, 1, 31, 9, 30), LocalDate.of(2027, 2, 1), LocalTime.of(8, 0)]
    }

    def "times are limited only on the first and last day"() {
        when:
        def seen = onFx {
            def picker = new SceneGraphBuilder().dateTimePicker(value: '2027-01-31T10:00', min: '2027-01-31T09:00', max: '2027-02-02T17:00')
            def first = picker.timePicker.items[0]
            picker.value = LocalDateTime.of(2027, 2, 1, 7, 0)
            def second = [picker.timePicker.items[0], isInvalid(picker)]
            picker.value = LocalDateTime.of(2027, 1, 30, 10, 0)
            [first, second, isInvalid(picker)]
        }

        then:
        seen == [LocalTime.of(9, 0), [LocalTime.MIDNIGHT, false], true]
    }

    def "a form notices a time that cannot be read"() {
        expect:
        onFx {
            def sg = new SceneGraphBuilder()
            def form = sg.formLayout { field(label: 'Start') { timePicker(id: 'start', value: '09:00') } }
            sg.start.editor.text = 'soon'
            form.errors
        } == [Start: 'This is not a valid value']
    }
}
