package demo.components

import groovyx.javafx.GroovyFX
import groovyx.javafx.SceneGraphBuilder
import javafx.beans.property.SimpleStringProperty
import javafx.collections.FXCollections
import javafx.scene.control.TableColumn

GroovyFX.start {
    SceneGraphBuilder sgb = delegate as SceneGraphBuilder
    sgb.with {
        stage(title: 'DataGrid Demo', width: 640, height: 400, visible: true) {
            scene {
                def data = FXCollections.observableArrayList(
                    [name: 'Alice',   role: 'Engineer',  dept: 'Backend'],
                    [name: 'Bob',     role: 'Designer',  dept: 'UX'],
                    [name: 'Charlie', role: 'Manager',   dept: 'Product'],
                    [name: 'Diana',   role: 'Engineer',  dept: 'Frontend'],
                    [name: 'Eve',     role: 'Analyst',   dept: 'Data']
                )

                borderPane {
                    top {
                        hbox(spacing: 8, style: '-fx-padding: 8;') {
                            label('Filter:')
                            def grid
                            def filter = textField(promptText: 'Type to filter...')
                            filter.textProperty().addListener { obs, old, nv ->
                                grid?.setFilterText(nv)
                            }
                        }
                    }
                    center {
                        def nameCol = new TableColumn<Map, String>('Name')
                        nameCol.cellValueFactory = { f -> new SimpleStringProperty(f.value.name as String) }

                        def roleCol = new TableColumn<Map, String>('Role')
                        roleCol.cellValueFactory = { f -> new SimpleStringProperty(f.value.role as String) }

                        def deptCol = new TableColumn<Map, String>('Department')
                        deptCol.cellValueFactory = { f -> new SimpleStringProperty(f.value.dept as String) }

                        dataGrid(items: data) {
                            // columns added programmatically — DSL column factories coming in future
                        }.tap {
                            addColumn(nameCol)
                            addColumn(roleCol)
                            addColumn(deptCol)
                        }
                    }
                }
            }
        }
    }
}
