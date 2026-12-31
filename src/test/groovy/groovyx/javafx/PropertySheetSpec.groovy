package groovyx.javafx

import groovyx.javafx.appsupport.UndoManager
import groovyx.javafx.components.ColorField
import groovyx.javafx.components.NumberField
import groovyx.javafx.components.TimePicker
import groovyx.javafx.test.FxTestSupport
import javafx.beans.property.SimpleStringProperty
import javafx.beans.property.StringProperty
import javafx.event.ActionEvent
import javafx.scene.control.CheckBox
import javafx.scene.control.ComboBox
import javafx.scene.control.DatePicker
import javafx.scene.control.TextField
import javafx.scene.paint.Color
import spock.lang.Specification

import java.time.LocalDate
import java.time.LocalTime

class PropertySheetSpec extends Specification {

    enum Visibility { PUBLIC, PRIVATE }

    static class Element {
        int size = 3
        boolean isAbstract
        Visibility visibility = Visibility.PUBLIC
        Color fill = Color.WHITE
        LocalDate made = LocalDate.of(2027, 1, 31)
        LocalTime at = LocalTime.NOON
        List ignored = []
        private final StringProperty name = new SimpleStringProperty('Order')
        StringProperty nameProperty() { name }
        String getName() { name.get() }
        void setName(String value) { name.set(value) }
    }

    def setupSpec() { GroovyFX.initJavaFX() }

    private static onFx(Closure work) { FxTestSupport.runFx(work) }

    private static void type(TextField editor, String text) {
        editor.text = text
        editor.fireEvent(new ActionEvent())
    }

    def "with no items it lists what it can edit, each with a fitting editor"() {
        when:
        def sheet = onFx { new SceneGraphBuilder().propertySheet(target: new Element()) }

        then:
        sheet.getEditor('Name').getClass() == TextField
        sheet.getEditor('Size') instanceof NumberField
        sheet.getEditor('Is abstract') instanceof CheckBox
        sheet.getEditor('Visibility') instanceof ComboBox
        sheet.getEditor('Fill') instanceof ColorField
        sheet.getEditor('Made') instanceof DatePicker
        sheet.getEditor('At') instanceof TimePicker
        sheet.getEditor('Ignored') == null
    }

    def "edits go to the target, each as one step to undo"() {
        given:
        def element = new Element()
        def history = new UndoManager()

        when:
        def seen = onFx {
            def sheet = new SceneGraphBuilder().propertySheet(target: element, undoManager: history)
            type(sheet.getEditor('Name'), 'Invoice')
            type(sheet.getEditor('Size'), '12')
            sheet.getEditor('Visibility').value = Visibility.PRIVATE
            def edited = [element.name, element.size, element.visibility, history.undoDescriptions]
            3.times { history.undo() }
            [edited, [element.name, element.size, element.visibility], sheet.getEditor('Size').value]
        }

        then:
        seen[0] == ['Invoice', 12, Visibility.PRIVATE, ['Change Visibility', 'Change Size', 'Change Name']]
        seen[1] == ['Order', 3, Visibility.PUBLIC]
        seen[2] == 3d
    }

    def "it follows a JavaFX property, and stops when the target changes"() {
        given:
        def first = new Element()
        def second = new Element(name: 'Second')

        when:
        def seen = onFx {
            def sheet = new SceneGraphBuilder().propertySheet(target: first)
            first.name = 'Renamed'
            def followed = sheet.getEditor('Name').text
            sheet.target = second
            first.name = 'Again'
            def other = sheet.getEditor('Name').text
            sheet.target = null
            [followed, other, sheet.getEditor('Name')]
        }

        then:
        seen == ['Renamed', 'Second', null]
    }

    def "a value that is refused is not stored"() {
        given:
        def element = new Element()

        when:
        def seen = onFx {
            def sheet = new SceneGraphBuilder().propertySheet(target: element) {
                propertyItem('Name', property: 'name', validate: { it ? null : 'A name is needed' })
                propertyItem('Size', property: 'size')
            }
            type(sheet.getEditor('Name'), '')
            type(sheet.getEditor('Size'), 'many')
            [sheet.getEditor('Name').accessibleHelp, element.name, element.size]
        }

        then:
        seen == ['A name is needed', 'Order', 3]
    }

    def "items can use a map, choices, or closures of their own"() {
        given:
        def row = [name: 'id', type: 'Long']
        def edits = []

        when:
        onFx {
            def sheet = new SceneGraphBuilder().propertySheet(target: row, onEdit: { item, before, after -> edits << [item.name, before, after] }) {
                propertyItem('Type', property: 'type', options: ['Long', 'String'])
                propertyItem('Shout', read: { it.name.toUpperCase() }, write: { target, value -> target.name = value.toLowerCase() })
                propertyItem('Length', read: { it.name.length() })
            }
            sheet.getEditor('Type').value = 'String'
            type(sheet.getEditor('Shout'), 'CODE')
            assert sheet.getEditor('Length').disabled
        }

        then:
        row == [name: 'code', type: 'String']
        edits == [['Type', 'Long', 'String'], ['Shout', 'ID', 'CODE']]
    }
}
