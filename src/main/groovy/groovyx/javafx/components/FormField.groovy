package groovyx.javafx.components

import javafx.beans.value.ChangeListener
import javafx.beans.value.ObservableValue
import javafx.beans.value.WritableValue
import javafx.collections.SetChangeListener
import javafx.css.PseudoClass
import javafx.scene.Node
import javafx.scene.control.Label
import javafx.scene.control.TextInputControl

/**
 * One labelled control in a {@link FormLayout}, and what makes its value acceptable.
 */
class FormField {

    /** Set by controls that check their own input, such as {@link NumberField}. */
    private static final PseudoClass INVALID = PseudoClass.getPseudoClass('invalid')
    /** Set on the control while its error is showing. */
    private static final PseudoClass ERROR = PseudoClass.getPseudoClass('error')

    String label

    /** Key in the form's {@code values} and {@code errors}; the label unless given. */
    String name

    /** Given the value, returns a message, or null or an empty string when it is fine. */
    Closure validate

    /** True, or the message to show when nothing was entered. */
    Object required

    Node content

    final Label errorLabel = new Label()

    private String error

    String getKey() { name ?: label }

    /** What is wrong with the present value, or null. */
    String getError() { error }

    Object getValue() { observableFor(content)?.value }

    void setValue(Object value) {
        def target = observableFor(content)
        if (target instanceof WritableValue && !target.bound) target.value = value
    }

    /** The value as the application wants it: a number field gives a number, not its text. */
    Object getTypedValue() {
        if (content instanceof CurrencyField) return content.typedValue
        content instanceof NumberField ? content.value : value
    }

    void onEdited(Closure action) {
        observableFor(content)?.addListener({ o, before, now -> action.call() } as ChangeListener)
        // a control can find its text wrong while its value stays the same
        content.pseudoClassStates.addListener({ SetChangeListener.Change change ->
            if (INVALID in [change.elementAdded, change.elementRemoved]) action.call()
        } as SetChangeListener)
    }

    /** Work out the error again, and show or hide it. */
    void check(boolean show) {
        def current = getValue()
        if (required && isMissing(current)) {
            error = required instanceof CharSequence ? required.toString() : "$label is required".toString()
        } else {
            error = validate?.call(current)?.toString() ?: null
            if (!error && content.pseudoClassStates.contains(INVALID)) error = 'This is not a valid value'
        }
        errorLabel.text = show && error ? error : ''
        content.pseudoClassStateChanged(ERROR, show && error != null)
        content.accessibleHelp = errorLabel.text ?: null
    }

    private static boolean isMissing(Object value) {
        value == null || value == false || (value instanceof CharSequence && value.toString().trim().empty)
    }

    /**
     * What the user edits in a control: its text, its tick or its value.
     * A check box also has a text property, but that is only its caption, so the tick comes first.
     */
    static ObservableValue observableFor(Node control) {
        if (control == null) return null
        if (control instanceof TextInputControl) return control.textProperty()
        def name = ['selectedProperty', 'valueProperty', 'textProperty'].find {
            control.metaClass.respondsTo(control, it)
        }
        name ? control."$name"() as ObservableValue : null
    }
}
