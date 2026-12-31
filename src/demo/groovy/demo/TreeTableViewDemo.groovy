package demo

import static groovyx.javafx.GroovyFX.start

/** A tree with columns. Double-click a name or a type to change it, or tick a box. */
start {
    def element = { String name, String type, boolean visible = true -> [name: name, type: type, visible: visible] }

    stage(title: 'Tree Table Demo', width: 620, height: 380, visible: true) {
        scene {
            vbox(spacing: 8, padding: 12) {
                treeTableView(id: 'table', vgrow: 'always', showRoot: false) {
                    treeTableColumn('Name', property: 'name', editable: true, prefWidth: 220)
                    treeTableColumn('Type', property: 'type', editable: true, prefWidth: 140)
                    treeTableColumn('Shown', property: 'visible', type: Boolean, editable: true, prefWidth: 70)
                    treeTableColumn('Length', property: { it.name.length() }, converter: { "$it letters" }, prefWidth: 110)
                    treeItem(value: element('model', 'package'), expanded: true) {
                        treeItem(value: element('Order', 'class'), expanded: true) {
                            treeItem(value: element('id', 'Long'))
                            treeItem(value: element('placed', 'LocalDate', false))
                        }
                        treeItem(value: element('Customer', 'class'), expanded: true) {
                            treeItem(value: element('name', 'String'))
                        }
                    }
                    onSelect { table, item -> selected.text = "Selected: ${item?.value?.name}" }
                }
                label('Nothing selected', id: 'selected')
            }
        }
    }
}
