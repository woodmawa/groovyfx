/*
 * SPDX-License-Identifier: Apache-2.0
 *
 * Copyright 2011-2024 the original author or authors.
 */
package groovyx.javafx

import javafx.beans.binding.Bindings
import javafx.beans.property.ReadOnlyObjectProperty
import javafx.beans.property.ReadOnlyObjectWrapper
import javafx.beans.value.ObservableValue
import javafx.util.Subscription

/**
 * A reactive state store inspired by Vuex/Pinia/Redux.
 *
 * Usage:
 * <pre>
 *   def store = new Store([count: 0])
 *   store.addReducer("increment") { state, payload -> state + [count: state.count + 1] }
 *   store.dispatch("increment")
 *   store.subscribe { state -> println state }
 *
 *   // Derived computed value (memoised)
 *   ObservableValue<Integer> count = store.select { it.count }
 * </pre>
 *
 * @param <S> state type
 */
class Store<S> {

    private final ReadOnlyObjectWrapper<S> stateWrapper
    private final Map<String, Closure<S>> reducers = [:]

    Store(S initialState) {
        stateWrapper = new ReadOnlyObjectWrapper<>(this, "state", initialState)
    }

    // ---- State access --------------------------------------------------------

    ReadOnlyObjectProperty<S> stateProperty() { stateWrapper.readOnlyProperty }

    S getState() { stateWrapper.get() }

    /** Direct state replacement (use sparingly — prefer dispatch). */
    void setState(S newState) { stateWrapper.set(newState) }

    // ---- Reducer registry ---------------------------------------------------

    /**
     * Register a reducer for a named action.
     * Reducer signature: (S currentState, Object payload) -> S newState
     * or: (S currentState) -> S newState  (payload ignored)
     */
    void addReducer(String actionName, Closure<S> reducer) {
        reducers[actionName] = reducer
    }

    // ---- Dispatch -----------------------------------------------------------

    /**
     * Dispatch a named action, optionally with a payload.
     * Runs the registered reducer and updates state atomically on the calling thread.
     * For JavaFX UI safety, call from the FX application thread or use Platform.runLater.
     */
    void dispatch(String actionName, Object payload = null) {
        Closure<S> reducer = reducers[actionName]
        if (reducer == null) {
            throw new IllegalArgumentException("No reducer registered for action: '${actionName}'")
        }
        S current = stateWrapper.get()
        S next = (reducer.maximumNumberOfParameters > 1)
            ? reducer.call(current, payload)
            : reducer.call(current)
        stateWrapper.set(next)
    }

    // ---- Update shorthand ---------------------------------------------------

    /**
     * Update state using a transformation closure (no named action needed).
     * updater: (S currentState) -> S newState
     */
    void update(Closure<S> updater) {
        stateWrapper.set(updater.call(stateWrapper.get()))
    }

    // ---- Derived selectors --------------------------------------------------

    /**
     * Returns a memoised ObservableValue derived from the state.
     * selector: (S state) -> V value
     *
     * The returned value updates whenever the state changes.
     */
    def <V> ObservableValue<V> select(Closure<V> selector) {
        return Bindings.createObjectBinding(
            { selector.call(stateWrapper.get()) } as java.util.concurrent.Callable<V>,
            stateWrapper.readOnlyProperty
        )
    }

    // ---- Subscriptions ------------------------------------------------------

    /**
     * Subscribe to state changes.
     * listener: (S newState) -> void
     * Returns a Subscription that can be cancelled with subscription.unsubscribe().
     */
    Subscription subscribe(Closure<Void> listener) {
        return stateWrapper.subscribe { val -> listener.call(val) }
    }
}
