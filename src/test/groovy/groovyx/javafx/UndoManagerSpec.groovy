package groovyx.javafx

import groovyx.javafx.appsupport.UndoManager
import javafx.beans.property.SimpleObjectProperty
import spock.lang.Specification

class UndoManagerSpec extends Specification {

    def history = new UndoManager()
    def value = new SimpleObjectProperty('a')

    def "undo and redo go back and forth, and the actions follow"() {
        expect:
        !history.undoAction.enabled && !history.redoAction.enabled

        when:
        history.change('Rename', value, 'b')

        then:
        value.get() == 'b'
        history.undoAction.enabled
        history.undoAction.name == 'Undo Rename'

        when:
        history.undoAction.fire()

        then:
        value.get() == 'a'
        !history.canUndo
        history.redoAction.name == 'Redo Rename'

        when:
        history.redoAction.fire()

        then:
        value.get() == 'b'
        !history.canRedo
    }

    def "a new step drops what could be redone, and setting the same value is no step"() {
        when:
        history.change('One', value, 'b')
        history.undo()
        history.change('Two', value, 'c')
        history.change('Same', value, 'c')

        then:
        !history.canRedo
        history.undoDescriptions == ['Two']
    }

    def "a group is one step"() {
        given:
        def other = new SimpleObjectProperty(1)

        when:
        history.group('Both') {
            history.change('x', value, 'b')
            history.group('inner') { history.change('y', other, 2) }
        }

        then:
        history.undoDescriptions == ['Both']

        when:
        history.undo()

        then:
        [value.get(), other.get()] == ['a', 1]
    }

    def "a group that fails leaves nothing behind"() {
        when:
        history.group('Broken') {
            history.change('x', value, 'b')
            throw new IllegalStateException('no')
        }

        then:
        thrown(IllegalStateException)
        value.get() == 'a'
        !history.canUndo
    }

    def "steps with the same merge key become one until the merge ends"() {
        when:
        ['b', 'c', 'd'].each { history.change('Drag', value, it, 'drag') }
        history.endMerge()
        history.change('Drag', value, 'e', 'drag')

        then:
        history.undoDescriptions == ['Drag', 'Drag']

        when:
        history.undo()
        history.undo()

        then:
        value.get() == 'a'
    }

    def "modified is false again after undoing back to the saved point"() {
        when:
        history.change('One', value, 'b')
        history.markSaved()

        then:
        !history.modified

        when:
        history.change('Two', value, 'c')

        then:
        history.modified

        when:
        history.undo()

        then:
        !history.modified

        when: 'the saved point is undone and replaced'
        history.undo()
        history.change('Other', value, 'z')

        then:
        history.modified
    }

    def "the history keeps to its limit"() {
        given:
        history.limit = 2

        when:
        ['b', 'c', 'd'].each { history.change(it, value, it) }
        3.times { history.undo() }

        then: 'the oldest step can no longer be undone, so the start counts as modified'
        value.get() == 'b'
        history.modified
    }

    def "a command cannot run another command"() {
        when:
        history.execute('Outer', { history.change('Inner', value, 'b') }, {})

        then:
        thrown(IllegalStateException)
    }
}
