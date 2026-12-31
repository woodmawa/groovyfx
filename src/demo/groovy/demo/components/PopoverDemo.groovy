package demo.components

import groovyx.javafx.GroovyFX

/** Panels that open beside a control. Escape or a click elsewhere closes them. */
GroovyFX.start {
    stage(title: 'Popover Demo', width: 520, height: 300, visible: true) {
        scene {
            hbox(spacing: 12, padding: 20, alignment: 'CENTER') {
                button('Filter') {
                    popover(title: 'Filter by') {
                        vbox(spacing: 6) {
                            checkBox('Classes', selected: true)
                            checkBox('Interfaces')
                            checkBox('Packages')
                        }
                    }
                }
                button('Rename') {
                    popover(id: 'rename', position: 'top') {
                        hbox(spacing: 6) {
                            textField(id: 'newName', text: 'Order')
                            button('Save', onAction: {
                                name.text = newName.text
                                rename.hide()
                            })
                        }
                    }
                }
                label('Order', id: 'name', style: '-fx-font-weight: bold;')
                button('Details') {
                    popover(title: 'Order', position: 'right') { label('A class in the package model') }
                }
            }
        }
    }
}
