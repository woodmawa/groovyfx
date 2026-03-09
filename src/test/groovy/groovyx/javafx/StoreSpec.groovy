/*
 * SPDX-License-Identifier: Apache-2.0
 *
 * Copyright 2011-2024 the original author or authors.
 */
package groovyx.javafx

import groovyx.javafx.Store
import spock.lang.Specification

class StoreSpec extends Specification {

    def "initial state is accessible"() {
        given: def store = new Store([count: 0])
        expect: store.state == [count: 0]
    }

    def "setState replaces state"() {
        given:
        def store = new Store("initial")
        when: store.setState("updated")
        then: store.state == "updated"
    }

    def "update transforms state"() {
        given:
        def store = new Store([count: 5])
        when: store.update { s -> [count: s.count + 1] }
        then: store.state == [count: 6]
    }

    def "addReducer and dispatch works"() {
        given:
        def store = new Store([count: 0])
        store.addReducer("increment") { s -> [count: s.count + 1] }
        store.addReducer("add") { s, payload -> [count: s.count + payload] }
        when:
        store.dispatch("increment")
        store.dispatch("add", 5)
        then: store.state == [count: 6]
    }

    def "dispatch unknown action throws"() {
        given: def store = new Store(0)
        when: store.dispatch("unknown")
        then: thrown(IllegalArgumentException)
    }

    def "select returns derived observable value"() {
        given:
        def store = new Store([count: 10])
        def countView = store.select { it.count }
        expect: countView.value == 10
        when: store.update { s -> [count: 99] }
        then: countView.value == 99
    }

    def "subscribe fires on state change"() {
        given:
        def store = new Store(0)
        def received = []
        store.subscribe { val -> received << val }
        when:
        store.setState(1)
        store.setState(2)
        then: received.containsAll([1, 2])
    }

    def "stateProperty is a ReadOnlyObjectProperty"() {
        given: def store = new Store("hello")
        expect:
        store.stateProperty() != null
        store.stateProperty().value == "hello"
    }
}
