package demo.components

import groovyx.javafx.GroovyFX

/** Press Submit to see the errors. Make the window narrow and the labels move above the fields. */
GroovyFX.start {
    stage(title: "FormLayout Demo", width: 560, height: 440, visible: true) {
        scene {
            vbox(spacing: 14, padding: 16) {
                label("FormLayout", style: "-fx-font-size: 20px; -fx-font-weight: bold;")

                formLayout(id: 'form', validateOn: 'submit', responsive: true, validate: { form ->
                    form.values.Role == 'Owner' && !form.values.Enabled ? 'An owner must be enabled' : null
                }) {
                    field(label: "Name", required: true) {
                        textField(promptText: "Ada Lovelace")
                    }
                    field(label: "Email", validate: { it?.contains("@") ? null : "Email must contain @" }) {
                        textField(promptText: "ada@example.com")
                    }
                    field(label: "Role", required: 'Pick a role') {
                        comboBox(items: ["User", "Admin", "Owner"])
                    }
                    field(label: "Logins a day") {
                        numberField(value: 5, min: 0, max: 100, decimalPlaces: 0)
                    }
                    field(label: "Enabled") {
                        checkBox("Account enabled", selected: true)
                    }
                }

                hbox(spacing: 10, alignment: 'CENTER_RIGHT') {
                    label(id: 'outcome')
                    button("Reset", onAction: { form.reset(); outcome.text = '' })
                    button("Submit", defaultButton: true, onAction: {
                        outcome.text = form.validate() ? 'Sent' : "${form.errors.size()} to put right"
                    })
                }
            }
        }
    }
}
