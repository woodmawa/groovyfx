/*
 * SPDX-License-Identifier: Apache-2.0
 */
package groovyx.javafx.components

import javafx.beans.property.ReadOnlyBooleanProperty
import javafx.beans.property.ReadOnlyBooleanWrapper
import javafx.geometry.HPos
import javafx.geometry.Insets
import javafx.geometry.VPos
import javafx.scene.Node
import javafx.scene.control.Label
import javafx.scene.layout.GridPane
import javafx.scene.layout.Priority
import javafx.scene.layout.VBox

/**
 * A form: labels beside their fields, with an error under each field that has one.
 *
 * <pre>{@code
 * formLayout(id: 'form', validateOn: 'submit', responsive: true) {
 *     field(label: 'Name', required: true) { textField() }
 *     field(label: 'Email', validate: { it?.contains('@') ? null : 'Not an email address' }) { textField() }
 * }
 * button('Save', onAction: { if (form.validate()) save(form.values) })
 * }</pre>
 *
 * <ul>
 *   <li>{@link #validate()} shows every error, goes to the first one, and says if there were none.</li>
 *   <li>{@code valid} and {@code errors} always tell the present state, whether shown or not.</li>
 *   <li>{@code validateOn}: {@code 'change'} shows errors all the time (the default),
 *       {@code 'submit'} only once {@link #validate()} has been called.</li>
 *   <li>{@code validate: { form -> message }} on the form itself checks fields against each other.</li>
 *   <li>{@code responsive: true} puts labels above the fields when narrower than {@code breakpoint}.</li>
 * </ul>
 */
class FormLayout extends GridPane {

    private static final String WHOLE_FORM = 'form'

    private final List<FormField> fields = []
    private final List<List<Node>> rows = []
    private final ReadOnlyBooleanWrapper valid = new ReadOnlyBooleanWrapper(this, 'valid', true)
    private final Label formError = new Label()
    private final Map<FormField, Object> initialValues = [:]

    private boolean responsive = false
    private boolean narrow = false
    private String validateOn = 'change'
    private boolean submitted = false

    /** With {@code responsive}, narrower than this puts each label above its field. */
    double breakpoint = 400

    /** Checks the form as a whole: given the form, returns a message or null. */
    Closure<?> formCheck

    FormLayout() {
        setHgap(10)
        setVgap(10)
        setPadding(new Insets(10))
        styleClass.add('groovyfx-form')
        formError.styleClass.add('form-error')
        formError.wrapText = true
        showOnlyWithText(formError)
        widthProperty().addListener { obs, old, width -> arrangeFor(width as double) }
    }

    // ---- validation

    /** Show all errors, move to the first field that has one, and return whether there were none. */
    boolean validate() {
        submitted = true
        refresh()
        fields.find { it.error }?.content?.requestFocus()
        isValid()
    }

    /** Put back the values the form started with, and in {@code submit} mode hide the errors. */
    void reset() {
        fields.each { FormField field -> field.value = initialValues[field] }
        submitted = false
        refresh()
    }

    boolean isValid() { valid.get() }
    ReadOnlyBooleanProperty validProperty() { valid.readOnlyProperty }

    /** Messages by field name (its label, unless {@code name} was given); the form's own is under "form". */
    Map<String, String> getErrors() {
        def errors = fields.findAll { it.error }.collectEntries { [it.key, it.error] }
        def whole = formMessage()
        if (whole) errors[WHOLE_FORM] = whole
        errors
    }

    /** What the user entered, by field name. */
    Map<String, Object> getValues() { fields.collectEntries { [it.key, it.typedValue] } }

    List<FormField> getFields() { fields.asImmutable() }

    private String formMessage() { formCheck?.call(this)?.toString() }

    private void refresh() {
        boolean show = submitted || validateOn == 'change'
        fields.each { it.check(show) }
        def whole = formMessage()
        formError.text = show && whole ? whole : ''
        valid.set(!whole && fields.every { !it.error })
    }

    String getValidateOn() { validateOn }
    void setValidateOn(String when) {
        if (!(when in ['change', 'submit'])) {
            throw new IllegalArgumentException("validateOn is 'change' or 'submit', not '$when'")
        }
        validateOn = when
        refresh()
    }

    // ---- content

    void addField(FormField field) {
        fields << field
        initialValues[field] = field.value
        addField(field.label, field.content, field.errorLabel)
        field.onEdited { refresh() }
        refresh()
    }

    void addField(String labelText, Node field) { addField(labelText, field, null) }

    void addField(String labelText, Node field, Label errorLabel) {
        Label label = new Label(labelText)
        label.labelFor = field
        label.minWidth = javafx.scene.layout.Region.USE_PREF_SIZE   // the field gives way first
        VBox cell = new VBox(2d, field)
        if (errorLabel) {
            if (!errorLabel.styleClass.contains('form-error')) errorLabel.styleClass.add('form-error')
            errorLabel.wrapText = true
            showOnlyWithText(errorLabel)
            cell.children.add(errorLabel)
        }
        GridPane.setHgrow(cell, Priority.ALWAYS)
        rows << [label, cell]
        children.remove(formError)
        children.addAll(label, cell, formError)
        arrange()
    }

    private static void showOnlyWithText(Label label) {
        label.visibleProperty().bind(label.textProperty().isNotEmpty())
        label.managedProperty().bind(label.visibleProperty())
    }

    // ---- layout

    boolean isResponsive() { responsive }
    void setResponsive(boolean responsive) {
        this.responsive = responsive
        arrangeFor(getWidth())
    }

    private void arrangeFor(double width) {
        boolean wanted = responsive && width > 0 && width < breakpoint
        if (wanted == narrow) return
        narrow = wanted
        arrange()
    }

    private void arrange() {
        rows.eachWithIndex { row, i ->
            def (label, cell) = row
            GridPane.setConstraints(label as Node, 0, narrow ? 2 * i : i)
            GridPane.setConstraints(cell as Node, narrow ? 0 : 1, narrow ? 2 * i + 1 : i)
            GridPane.setHalignment(label as Node, narrow ? HPos.LEFT : HPos.RIGHT)
            GridPane.setValignment(label as Node, narrow ? VPos.BOTTOM : VPos.TOP)
            GridPane.setMargin(label as Node, narrow ? Insets.EMPTY : new Insets(4, 0, 0, 0))
        }
        GridPane.setConstraints(formError, narrow ? 0 : 1, narrow ? 2 * rows.size() : rows.size())
    }
}
