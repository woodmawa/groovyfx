package groovyx.javafx

import groovyx.javafx.components.CheckTreeItem
import groovyx.javafx.components.CheckTreeView
import groovyx.javafx.components.CurrencyField
import groovyx.javafx.components.DataGrid
import groovyx.javafx.components.NumberField
import javafx.collections.FXCollections
import javafx.scene.control.CheckBox
import javafx.scene.control.Label
import spock.lang.Specification

import java.util.concurrent.FutureTask

/** Regression tests for component behaviour that only shows up when a control is actually used. */
class ComponentBugsSpec extends Specification {

    def setupSpec() { GroovyFX.initJavaFX() }

    private static <T> T onFx(Closure<T> work) {
        def task = new FutureTask<T>(work)
        GroovyFX.runOnFxThread { task.run() }
        task.get()
    }

    private static boolean isInvalid(node) {
        node.pseudoClassStates.any { it.pseudoClassName == 'invalid' }
    }

    private static CheckTreeView.CheckTreeCell cellFor(CheckTreeItem item) {
        def cell = new CheckTreeView.CheckTreeCell()
        cell.updateTreeItem(item)
        cell.updateItem(item.value, false)
        cell
    }

    def "clicking a checkTreeView checkbox checks the item"() {
        given:
        def item = new CheckTreeItem('A')

        when:
        onFx { (cellFor(item).graphic as CheckBox).fire() }

        then:
        item.checked
    }

    def "a checkTreeView checkbox follows its item and lets go of it when the cell is reused"() {
        given:
        def first = new CheckTreeItem('A')
        def second = new CheckTreeItem('B')

        when:
        def seen = onFx {
            def cell = cellFor(first)
            def box = cell.graphic as CheckBox
            first.checked = true
            def followed = box.selected
            cell.updateTreeItem(second)
            cell.updateItem('B', false)
            def afterReuse = box.selected
            box.fire()
            [followed, afterReuse, first.checked, second.checked]
        }

        then:
        seen == [true, false, true, true]
    }

    def "clicking one child shows the parent as partly checked, and clicking the parent checks them all"() {
        given:
        def parent = new CheckTreeItem('P')
        def a = new CheckTreeItem('A')
        def b = new CheckTreeItem('B')
        parent.children.addAll(a, b)

        when:
        def seen = onFx {
            def parentBox = cellFor(parent).graphic as CheckBox
            (cellFor(a).graphic as CheckBox).fire()
            def partly = [parentBox.selected, parentBox.indeterminate]
            parentBox.fire()
            [partly, [parentBox.selected, parentBox.indeterminate], a.checked, b.checked]
        }

        then:
        seen == [[false, true], [true, false], true, true]
    }

    def "field validation on a checkBox follows the tick, not the label"() {
        when:
        def seen = onFx {
            def sg = new SceneGraphBuilder()
            def form = sg.formLayout {
                field(label: 'Terms', validate: { it == true ? null : 'Must be accepted' }) {
                    checkBox('I accept', id: 'terms')
                }
            }
            def error = form.children.find { it instanceof Label && it.styleClass.contains('form-error') }
            def before = error.text
            sg.terms.selected = true
            [before, error.text]
        }

        then:
        seen == ['Must be accepted', '']
    }

    def "dataGrid shows rows added to the application's own list"() {
        given:
        def rows = FXCollections.observableArrayList('Apple', 'Banana')
        def grid = new DataGrid<String>()
        grid.items = rows

        when:
        rows << 'Cherry'

        then:
        grid.tableView.items == ['Apple', 'Banana', 'Cherry']
    }

    def "dataGrid keeps its filter when the items are replaced"() {
        given:
        def grid = new DataGrid<String>()
        grid.filterText = 'ap'

        when:
        grid.items = FXCollections.observableArrayList('Apple', 'Banana')

        then:
        grid.tableView.items == ['Apple']
    }

    def "a paginated dataGrid follows its list and falls back when the last page disappears"() {
        given:
        def rows = FXCollections.observableArrayList(1..5)
        def grid = new DataGrid<Integer>(pageSize: 2)
        grid.items = rows
        grid.paginated = true

        when:
        grid.bottom.currentPageIndex = 2

        then:
        grid.tableView.items == [5]

        when:
        rows.remove(4)

        then:
        grid.tableView.items == [3, 4]
    }

    def "dataGrid accepts a plain list and tableColumn children in the DSL"() {
        when:
        DataGrid grid = onFx {
            new SceneGraphBuilder().dataGrid(items: [[name: 'Alice'], [name: 'Bob']]) {
                tableColumn('Name', property: 'name')
            }
        }

        then:
        grid.tableView.items.size() == 2
        grid.tableView.columns*.text == ['Name']
        grid.tableView.columns[0].getCellData(0) == 'Alice'
    }

    def "numberField rounds a set value to decimalPlaces and rejects typed text with more"() {
        given:
        def field = new NumberField(decimalPlaces: 2)

        when:
        field.value = 3.14159d

        then:
        field.text == '3.14'
        field.value == 3.14d

        when:
        field.text = '3.141'

        then:
        isInvalid(field)
    }

    def "numberField re-checks its text when the range changes"() {
        given:
        def field = new NumberField(value: 50d)

        when:
        field.max = 10d

        then:
        isInvalid(field)
    }

    def "numberField shows a value set through its property"() {
        given:
        def field = new NumberField()

        when:
        field.valueProperty().set(12.5d)

        then:
        field.text == '12.5'
    }

    def "currencyField does not mark its own formatted display as invalid"() {
        given:
        def field = new CurrencyField(locale: Locale.UK)
        field.typedValue = 1234.5G

        when:
        field.formatDisplay()

        then:
        field.text == '£1,234.50'
        !isInvalid(field)

        when:
        field.max = 10d

        then:
        isInvalid(field)
    }
}
