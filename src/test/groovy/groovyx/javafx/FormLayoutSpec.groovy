package groovyx.javafx

import groovyx.javafx.test.FxTestSupport
import javafx.scene.layout.GridPane
import spock.lang.Specification

class FormLayoutSpec extends Specification {

    def setupSpec() { GroovyFX.initJavaFX() }

    private static onFx(Closure work) { FxTestSupport.runFx(work) }

    private static SceneGraphBuilder build(Map options = [:]) {
        def sg = new SceneGraphBuilder()
        sg.formLayout([id: 'form'] + options) {
            field(label: 'Name', required: true) { textField(id: 'nameField') }
            field(label: 'Size', name: 'size') { numberField(id: 'sizeField', value: 5, max: 10) }
            field(label: 'Kind', validate: { it ? null : 'Pick one' }) { comboBox(id: 'kind', items: ['class', 'interface']) }
        }
        sg
    }

    private static List<String> shown(form) { form.fields*.errorLabel*.text }

    def "valid and errors follow what is typed"() {
        when:
        def seen = onFx {
            def sg = build()
            def before = [sg.form.valid, sg.form.errors]
            sg.nameField.text = 'Order'
            sg.kind.value = 'class'
            [before, [sg.form.valid, sg.form.errors], sg.form.values]
        }

        then:
        seen[0] == [false, [Name: 'Name is required', Kind: 'Pick one']]
        seen[1] == [true, [:]]
        seen[2] == [Name: 'Order', size: 5d, Kind: 'class']
    }

    def "a control's own check counts as an error"() {
        expect:
        onFx {
            def sg = build()
            sg.sizeField.text = '11'
            sg.form.errors.size
        } == 'This is not a valid value'
    }

    def "with validateOn submit, errors wait for validate"() {
        when:
        def seen = onFx {
            def sg = build(validateOn: 'submit')
            sg.nameField.text = 'x'
            sg.nameField.text = ''
            def before = [shown(sg.form), sg.form.valid]
            def answer = sg.form.validate()
            def after = shown(sg.form)
            sg.nameField.text = 'Order'   // now it is live
            [before, answer, after, shown(sg.form)]
        }

        then:
        seen[0] == [['', '', ''], false]
        !seen[1]
        seen[2] == ['Name is required', '', 'Pick one']
        seen[3] == ['', '', 'Pick one']
    }

    def "reset puts back the first values and hides the errors"() {
        when:
        def seen = onFx {
            def sg = build(validateOn: 'submit')
            sg.nameField.text = 'Order'
            sg.sizeField.text = '99'
            sg.kind.value = 'class'
            sg.form.validate()
            sg.form.reset()
            [sg.form.values, shown(sg.form)]
        }

        then:
        seen == [[Name: '', size: 5d, Kind: null], ['', '', '']]
    }

    def "a form can check its fields against each other"() {
        when:
        def seen = onFx {
            def sg = new SceneGraphBuilder()
            def form = sg.formLayout(validate: { it.values.From > it.values.To ? 'From is after To' : null }) {
                field(label: 'From') { textField(id: 'from', text: 'b') }
                field(label: 'To') { textField(text: 'c') }
            }
            def before = form.valid
            sg.from.text = 'd'
            [before, form.valid, form.errors]
        }

        then:
        seen == [true, false, [form: 'From is after To']]
    }

    def "a responsive form puts labels above the fields when it is narrow"() {
        when:
        def seen = onFx {
            def form = build(responsive: true).form
            [600d, 300d, 600d].collect { width ->
                form.resize(width, 400)
                def (label, cell) = form.children.take(2)
                [GridPane.getColumnIndex(label), GridPane.getRowIndex(label), GridPane.getColumnIndex(cell), GridPane.getRowIndex(cell)]
            }
        }

        then:
        seen == [[0, 0, 1, 0], [0, 0, 0, 1], [0, 0, 1, 0]]
    }
}
