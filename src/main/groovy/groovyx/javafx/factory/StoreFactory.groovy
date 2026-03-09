/*
 * SPDX-License-Identifier: Apache-2.0
 *
 * Copyright 2011-2024 the original author or authors.
 */
package groovyx.javafx.factory

import groovy.util.FactoryBuilderSupport
import groovyx.javafx.Store

/**
 * Factory for the {@code store} DSL keyword.
 * Returns a Store instance — not a visual Node, but a reactive state container.
 *
 * Usage:
 * <pre>
 *   def appStore = store(initialState: [count: 0])
 *   appStore.addReducer("increment") { s -> [count: s.count + 1] }
 * </pre>
 */
class StoreFactory extends AbstractFactory {

    @Override
    Object newInstance(FactoryBuilderSupport builder, Object name, Object value, Map attributes) {
        def initialState = attributes?.remove("initialState") ?: value ?: [:]
        return new Store(initialState)
    }

    @Override
    boolean isLeaf() { true }

    @Override
    boolean isHandlingErrors() { false }
}
