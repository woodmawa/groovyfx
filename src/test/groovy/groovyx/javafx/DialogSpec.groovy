package groovyx.javafx

import groovyx.javafx.appsupport.Dialogs
import groovyx.javafx.appsupport.Theme
import groovyx.javafx.test.FxTestSupport
import javafx.application.Platform
import javafx.scene.control.ButtonBar
import javafx.scene.control.ButtonType
import javafx.scene.control.DialogPane
import javafx.stage.Window
import spock.lang.Specification

class DialogSpec extends Specification {

    def setupSpec() { GroovyFX.initJavaFX() }

    private static onFx(Closure work) { FxTestSupport.runFx(work) }

    /** Runs once the next dialog is open; the caller is blocked in showAndWait at that point. */
    private static void whenOpen(Closure work) {
        Platform.runLater {
            def pane = Window.windows*.scene*.root.find { it instanceof DialogPane } as DialogPane
            try {
                work.call(pane)
            } finally {
                pane?.scene?.window?.hide()
            }
        }
    }

    private static press(DialogPane pane, String caption) {
        pane.lookupButton(pane.buttonTypes.find { it.text == caption }).fire()
    }

    def "captions become buttons, and the first one accepts"() {
        when:
        def types = Dialogs.buttonTypes(['Delete', 'Archive', 'cancel'])

        then:
        types*.text == ['Delete', 'Archive', ButtonType.CANCEL.text]
        types*.buttonData == [ButtonBar.ButtonData.OK_DONE, ButtonBar.ButtonData.OTHER, ButtonBar.ButtonData.CANCEL_CLOSE]
    }

    def "confirm is true only for the first button"() {
        expect:
        onFx {
            whenOpen { press(it, pressed) }
            new SceneGraphBuilder().confirm('Delete it?', buttons: ['Delete', 'Keep'])
        } == answer

        where:
        pressed  || answer
        'Delete' || true
        'Keep'   || false
    }

    def "a dialog answers with its result, or null when cancelled"() {
        expect:
        onFx {
            def sg = new SceneGraphBuilder()
            whenOpen { press(it, pressed) }
            sg.dialog(title: 'Rename', buttons: ['Save', 'Keep'], result: { sg.nameField.text }) {
                textField(id: 'nameField', text: 'New name')
            }.open()
        } == answer

        where:
        pressed || answer
        'Save'  || 'New name'
        'Keep'  || null
    }

    def "a dialog stays open while its form has errors"() {
        when:
        def seen = onFx {
            def sg = new SceneGraphBuilder()
            def open = []
            whenOpen { pane ->
                press(pane, 'Save')
                open << pane.scene.window.showing
                open << sg.form.fields[0].errorLabel.text
                sg.nameField.text = 'Order'
                press(pane, 'Save')
                open << pane.scene?.window?.showing
            }
            def answer = sg.dialog(buttons: ['Save', 'Cancel'], result: { sg.form.values }) {
                vbox {
                    formLayout(id: 'form', validateOn: 'submit') {
                        field(label: 'Name', required: true) { textField(id: 'nameField') }
                    }
                }
            }.open()
            open + [answer]
        }

        then:
        seen[0]
        seen[1] == 'Name is required'
        !seen[2]
        seen[3] == [Name: 'Order']
    }

    def "a dialog belongs to its owner's window and has its look"() {
        when:
        def seen = onFx {
            def sg = new SceneGraphBuilder()
            def stage = sg.stage { scene(theme: 'dark', stylesheets: ['own.css']) { label('x', id: 'anchor') } }
            def alert = Dialogs.messageDialog([owner: sg.anchor], 'Hello', 'warning', ['OK'])
            [alert.owner.is(stage), alert.dialogPane.stylesheets as List]
        }

        then:
        seen == [true, [Theme.STYLESHEET, Theme.DARK_STYLESHEET, 'own.css']]
    }
}
