package groovyx.javafx

import groovyx.javafx.components.CheckTreeItem
import groovyx.javafx.components.CheckTreeView
import spock.lang.Specification

class CheckTreeViewSpec extends Specification {

    def "CheckTreeView has correct style class"() {
        when:
        def tv = new CheckTreeView()

        then:
        tv.styleClass.contains('groovyfx-check-tree-view')
    }

    def "CheckTreeItem default state is unchecked"() {
        when:
        def item = new CheckTreeItem('Root')

        then:
        !item.isChecked()
        !item.isIndeterminate()
    }

    def "checking parent cascades to children"() {
        given:
        def parent = new CheckTreeItem('Parent')
        def child1 = new CheckTreeItem('Child1')
        def child2 = new CheckTreeItem('Child2')
        parent.children.addAll(child1, child2)

        when:
        parent.setChecked(true)

        then:
        child1.isChecked()
        child2.isChecked()
    }

    def "unchecking parent cascades to children"() {
        given:
        def parent = new CheckTreeItem('Parent')
        def child = new CheckTreeItem('Child')
        parent.children.add(child)
        parent.setChecked(true)

        when:
        parent.setChecked(false)

        then:
        !child.isChecked()
    }

    def "checking one child sets parent to indeterminate"() {
        given:
        def parent = new CheckTreeItem('Parent')
        def child1 = new CheckTreeItem('Child1')
        def child2 = new CheckTreeItem('Child2')
        parent.children.addAll(child1, child2)

        when:
        child1.setChecked(true)

        then:
        !parent.isChecked()
        parent.isIndeterminate()
    }

    def "getCheckedItems returns all checked values"() {
        given:
        def root = new CheckTreeItem('Root')
        def a = new CheckTreeItem('A')
        def b = new CheckTreeItem('B')
        root.children.addAll(a, b)
        def tv = new CheckTreeView(root)

        when:
        a.setChecked(true)

        then:
        def checked = tv.getCheckedItems()
        checked.contains('A')
        !checked.contains('B')
    }
}
