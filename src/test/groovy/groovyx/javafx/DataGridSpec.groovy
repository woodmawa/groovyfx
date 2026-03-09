package groovyx.javafx

import groovyx.javafx.components.DataGrid
import javafx.collections.FXCollections
import javafx.scene.control.TableColumn
import spock.lang.Specification

class DataGridSpec extends Specification {

    def "DataGrid has correct style class"() {
        when:
        def grid = new DataGrid()

        then:
        grid.styleClass.contains('groovyfx-data-grid')
    }

    def "tableView is the center node"() {
        when:
        def grid = new DataGrid()

        then:
        grid.center == grid.tableView
    }

    def "setItems populates the source list"() {
        given:
        def grid = new DataGrid<String>()
        def data = FXCollections.observableArrayList('Alpha', 'Beta', 'Gamma')

        when:
        grid.setItems(data)

        then:
        grid.items.size() == 3
    }

    def "addColumn registers a column on the tableView"() {
        given:
        def grid = new DataGrid<String>()
        def col = new TableColumn<String, String>('Name')

        when:
        grid.addColumn(col)

        then:
        grid.tableView.columns.size() == 1
        grid.tableView.columns[0].text == 'Name'
    }

    def "filterText property filters items by toString"() {
        given:
        def grid = new DataGrid<String>()
        grid.setItems(FXCollections.observableArrayList('Apple', 'Banana', 'Apricot'))

        when:
        grid.setFilterText('Ap')

        then:
        grid.tableView.items.size() == 2
    }

    def "clearing filterText shows all items"() {
        given:
        def grid = new DataGrid<String>()
        grid.setItems(FXCollections.observableArrayList('Apple', 'Banana'))
        grid.setFilterText('Apple')

        when:
        grid.setFilterText('')

        then:
        grid.tableView.items.size() == 2
    }

    def "sortable property defaults to true"() {
        when:
        def grid = new DataGrid()

        then:
        grid.sortable == true
    }

    def "setSortable false propagates to columns"() {
        given:
        def grid = new DataGrid<String>()
        def col = new TableColumn<String, String>('Name')
        grid.addColumn(col)

        when:
        grid.setSortable(false)

        then:
        grid.tableView.columns[0].sortable == false
    }

    def "addColumn respects sortable=false"() {
        given:
        def grid = new DataGrid<String>()
        grid.setSortable(false)

        when:
        def col = new TableColumn<String, String>('Email')
        grid.addColumn(col)

        then:
        col.sortable == false
    }

    def "column() is synonym for addColumn()"() {
        given:
        def grid = new DataGrid<String>()
        def col = new TableColumn<String, String>('Alias')

        when:
        grid.column(col)

        then:
        grid.tableView.columns.contains(col)
    }

    def "paginated property defaults to false"() {
        when:
        def grid = new DataGrid()

        then:
        grid.paginated == false
    }

    def "pageSize property defaults to 25"() {
        when:
        def grid = new DataGrid()

        then:
        grid.pageSize == 25
    }

    def "setPaginated true adds Pagination to bottom"() {
        given:
        def grid = new DataGrid<String>()
        grid.setItems(FXCollections.observableArrayList('A', 'B', 'C'))

        when:
        grid.setPaginated(true)

        then:
        grid.bottom != null
    }

    def "setPaginated false removes Pagination"() {
        given:
        def grid = new DataGrid<String>()
        grid.setItems(FXCollections.observableArrayList('A', 'B'))
        grid.setPaginated(true)

        when:
        grid.setPaginated(false)

        then:
        grid.bottom == null
    }

    def "pagination slices items to pageSize"() {
        given:
        def items = FXCollections.observableArrayList((1..30).collect { "Item $it" })
        def grid = new DataGrid<String>()
        grid.setItems(items)
        grid.setPageSize(10)

        when:
        grid.setPaginated(true)

        then:
        grid.tableView.items.size() == 10
    }
}
