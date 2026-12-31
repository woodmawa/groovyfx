package groovyx.javafx.components

import javafx.beans.value.ObservableValue
import javafx.scene.Node
import javafx.scene.control.TextInputControl

/**
 * Wrapper node for FormLayout rows.
 *
 * Used by the DSL:
 *   field(label: "Name", validate: { ... }) { textField(...) }
 */
class FormField {
    String label
    Closure validate
    Node content

    /**
     * What the user edits in a control: its text, its tick or its value.
     * A check box also has a text property, but that is only its caption, so the tick comes first.
     */
    static ObservableValue observableFor(Node control) {
        if (control instanceof TextInputControl) return control.textProperty()
        def name = ['selectedProperty', 'valueProperty', 'textProperty'].find {
            control.metaClass.respondsTo(control, it)
        }
        name ? control."$name"() as ObservableValue : null
    }
}
