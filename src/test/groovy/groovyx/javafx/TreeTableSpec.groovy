package groovyx.javafx

import groovyx.javafx.test.FxTestSupport
import javafx.beans.property.SimpleStringProperty
import javafx.beans.property.StringProperty
import javafx.event.Event
import javafx.scene.control.TreeTableColumn
import javafx.scene.control.TreeTablePosition
import javafx.scene.control.TreeTableView
import spock.lang.Specification

class TreeTableSpec extends Specification {

    static class Element {
        String kind
        int size
        private final StringProperty name = new SimpleStringProperty()
        StringProperty nameProperty() { name }
        String getName() { name.get() }
        void setName(String value) { name.set(value) }
    }

    def setupSpec() { GroovyFX.initJavaFX() }

    private static onFx(Closure work) { FxTestSupport.runFx(work) }

    private static edit(TreeTableView table, TreeTableColumn column, int row, Object value) {
        def event = new TreeTableColumn.CellEditEvent(table, new TreeTablePosition(table, row, column),
                TreeTableColumn.editCommitEvent(), value)
        Event.fireEvent(column, event)
    }

    def "columns read beans, JavaFX properties, maps and closures"() {
        given:
        def order = new Element(name: 'Order', kind: 'class', size: 3)

        when:
        def cells = onFx {
            def table = new SceneGraphBuilder().treeTableView {
                treeTableColumn('Name', property: 'name')
                treeTableColumn('Kind', property: 'kind')
                treeTableColumn('Double', property: { it.size * 2 })
                treeItem(value: order, expanded: true) {
                    treeItem(value: [name: 'id', kind: 'attribute', size: 1])
                }
            }
            (0..1).collect { row -> table.columns.collect { it.getCellData(row) } }
        }

        then:
        cells == [['Order', 'class', 6], ['id', 'attribute', 2]]
    }

    def "a column follows a JavaFX property"() {
        given:
        def order = new Element(name: 'Order')

        expect:
        onFx {
            def table = new SceneGraphBuilder().treeTableView {
                treeTableColumn('Name', property: 'name')
                treeItem(value: order)
            }
            def cell = table.columns[0].getCellObservableValue(0)
            order.name = 'Invoice'
            cell.value
        } == 'Invoice'
    }

    def "an edit goes back to the item, and makes the table editable"() {
        given:
        def order = new Element(name: 'Order', size: 3)
        def attribute = [name: 'id', size: 1]

        when:
        def editable = onFx {
            def table = new SceneGraphBuilder().treeTableView {
                treeTableColumn('Name', property: 'name', editable: true)
                treeTableColumn('Size', property: 'size', type: Integer, editable: true)
                treeItem(value: order, expanded: true) { treeItem(value: attribute) }
            }
            edit(table, table.columns[0], 0, 'Invoice')
            edit(table, table.columns[1], 1, 9)
            table.editable
        }

        then:
        editable
        order.name == 'Invoice'
        attribute.size == 9
    }

    def "a table with no editable column stays read only"() {
        expect:
        !onFx {
            new SceneGraphBuilder().treeTableView { treeTableColumn('Name', property: 'name') }
        }.editable
    }
}
