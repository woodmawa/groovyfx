package demo

import static groovyx.javafx.GroovyFX.start

/** Messages, questions, and a dialog that holds a form. Each one waits for its answer. */
start {
    stage(title: "Dialog Demo", width: 460, height: 260, visible: true) {
        scene {
            vbox(spacing: 12, padding: 16) {
                button('Show message', onAction: {
                    alert('The model has been saved.', title: 'Saved')
                })
                button('Show confirmation', onAction: {
                    def yes = confirm('This cannot be undone.', header: 'Delete the class Order?', buttons: ['Delete', 'Cancel'])
                    answer.text = yes ? 'Deleted' : 'Kept'
                })
                button('Ask for text', onAction: {
                    answer.text = "You typed: ${prompt('New name', value: 'Order')}"
                })
                button('Edit in a form', onAction: {
                    def edited = dialog(title: 'Edit class', buttons: ['Save', 'Cancel'], result: { classForm.values }) {
                        formLayout(id: 'classForm', validateOn: 'submit') {
                            field(label: 'Name', required: true) { textField(promptText: 'Order') }
                            field(label: 'Kind') { comboBox(items: ['class', 'interface'], value: 'class') }
                            field(label: 'Abstract') { checkBox() }
                        }
                    }.open()
                    answer.text = edited ? "Saved: $edited" : 'Cancelled'
                })
                label(id: 'answer')
            }
        }
    }
}
