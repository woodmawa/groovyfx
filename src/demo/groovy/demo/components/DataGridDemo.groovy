package demo.components

import groovyx.javafx.GroovyFX
import groovyx.javafx.SceneGraphBuilder
import javafx.collections.FXCollections

GroovyFX.start {
    SceneGraphBuilder sgb = delegate as SceneGraphBuilder
    sgb.with {
        def people = FXCollections.observableArrayList(
            [name: 'Alice',   role: 'Engineer', dept: 'Backend'],
            [name: 'Bob',     role: 'Designer', dept: 'UX'],
            [name: 'Charlie', role: 'Manager',  dept: 'Product'],
            [name: 'Diana',   role: 'Engineer', dept: 'Frontend'],
            [name: 'Eve',     role: 'Analyst',  dept: 'Data']
        )

        stage(title: 'DataGrid Demo', width: 640, height: 400, visible: true) {
            scene {
                borderPane {
                    top {
                        hbox(spacing: 8, padding: 8, alignment: 'CENTER_LEFT') {
                            label('Filter:')
                            textField(id: 'filter', promptText: 'Type to filter...')
                            // The grid follows the list, so changing the list is enough
                            button('Add a person', id: 'add', onAction: {
                                people << [name: "Person ${people.size() + 1}", role: 'New starter', dept: 'Data']
                            })
                            checkBox('Pages of 3', id: 'paged')
                        }
                    }
                    center {
                        dataGrid(id: 'grid', items: people, pageSize: 3) {
                            tableColumn('Name', property: 'name')
                            tableColumn('Role', property: 'role')
                            tableColumn('Department', property: 'dept')
                        }
                    }
                }
            }
        }
        grid.filterTextProperty().bind(filter.textProperty())
        grid.paginatedProperty().bind(paged.selectedProperty())
    }
}
