package groovyx.javafx

import groovyx.javafx.components.Breadcrumb
import groovyx.javafx.components.BreadcrumbItem
import spock.lang.Specification

class BreadcrumbSpec extends Specification {

    def "Breadcrumb has correct style class"() {
        when:
        def bc = new Breadcrumb()

        then:
        bc.styleClass.contains('groovyfx-breadcrumb')
    }

    def "default separator is ' / '"() {
        when:
        def bc = new Breadcrumb()

        then:
        bc.separator == ' / '
    }

    def "addCrumb increases crumb count"() {
        given:
        def bc = new Breadcrumb()

        when:
        bc.addCrumb(new BreadcrumbItem('Home'))
        bc.addCrumb(new BreadcrumbItem('Products'))

        then:
        bc.crumbs.size() == 2
        bc.crumbs[0].label == 'Home'
        bc.crumbs[1].label == 'Products'
    }

    def "separator is configurable"() {
        given:
        def bc = new Breadcrumb()

        when:
        bc.setSeparator(' > ')

        then:
        bc.separator == ' > '
    }

    def "crumb() convenience method works"() {
        given:
        def bc = new Breadcrumb()
        boolean fired = false

        when:
        bc.crumb('Home') { fired = true }

        then:
        bc.crumbs.size() == 1
        bc.crumbs[0].label == 'Home'
        bc.crumbs[0].onAction != null
    }

    def "BreadcrumbItem toString returns label"() {
        when:
        def item = new BreadcrumbItem('Products')

        then:
        item.toString() == 'Products'
    }
}
