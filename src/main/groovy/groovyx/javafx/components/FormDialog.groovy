/*
 * SPDX-License-Identifier: Apache-2.0
 */
package groovyx.javafx.components

import groovyx.javafx.appsupport.Dialogs
import javafx.event.ActionEvent
import javafx.scene.Node
import javafx.scene.Parent
import javafx.scene.control.ButtonType
import javafx.scene.control.Dialog
import javafx.scene.layout.VBox

/**
 * A dialog that holds your own content, usually a form.
 *
 * <pre>{@code
 * def edited = dialog(title: 'Edit class', buttons: ['Save', 'Cancel'], result: { nameField.text }) {
 *     formLayout { field(label: 'Name', required: true) { textField(id: 'nameField') } }
 * }.open()
 * }</pre>
 *
 * <p>{@link #open()} waits for the answer: what {@code result} returns when the first button was
 * pressed (or that button's {@link ButtonType} when there is no {@code result}), and null when the
 * dialog was cancelled or closed. While a form inside has errors, the first button shows them
 * instead of closing the dialog.</p>
 */
class FormDialog extends Dialog<Object> {

    /** Works out the answer once the first button is pressed. In the DSL this is {@code result}. */
    Closure answer

    FormDialog() {
        getDialogPane().styleClass.add('groovyfx-dialog')
        setButtons(['OK', 'Cancel'])
        setResultConverter { ButtonType pressed ->
            if (!pressed.is(getAcceptButton())) return null
            answer ? answer.call() : pressed
        }
    }

    /**
     * Captions or {@link ButtonType}s. The first one accepts; "Cancel", "Close" and "No" close
     * the dialog without an answer, and so does any other.
     */
    void setButtons(List buttons) {
        def types = Dialogs.buttonTypes(buttons)
        def pane = getDialogPane()
        pane.buttonTypes.setAll(types)
        pane.lookupButton(types[0]).addEventFilter(ActionEvent.ACTION) { event ->
            if (forms(pane.content).every { it.validate() }) return
            event.consume()
            pane.scene?.window?.sizeToScene()   // make room for the messages
        }
    }

    ButtonType getAcceptButton() { getDialogPane().buttonTypes[0] }

    void add(Node node) {
        def pane = getDialogPane()
        def present = pane.content
        if (present == null) pane.content = node
        else if (present.styleClass.contains('groovyfx-dialog-content')) present.children.add(node)
        else {
            def box = new VBox(10d)
            box.styleClass.add('groovyfx-dialog-content')
            pane.content = box
            box.children.addAll(present, node)
        }
    }

    /** Shows the dialog and waits for the answer. */
    Object open() {
        Dialogs.prepare(this)
        showAndWait().orElse(null)
    }

    private static List<FormLayout> forms(Node node) {
        if (node instanceof FormLayout) return [node]
        node instanceof Parent ? node.childrenUnmodifiable.collectMany { forms(it) } : []
    }
}
