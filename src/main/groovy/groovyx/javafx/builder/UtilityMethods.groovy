/*
 * SPDX-License-Identifier: Apache-2.0
 *
 * Copyright 2011-2021 the original author or authors.
 *
 * Licensed under the Apache License, Version 2.0 (the "License")
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package groovyx.javafx.builder

import groovy.util.Factory
import groovy.util.logging.Slf4j
import groovyx.javafx.components.Notification
import groovyx.javafx.factory.ComponentClassFactory
import javafx.application.Platform
import javafx.beans.value.ObservableValue
import javafx.concurrent.Worker
import javafx.scene.paint.Color
import javafx.stage.Stage
import javafx.util.Duration

import java.util.function.Consumer

/**
 * Trait providing utility DSL methods for SceneGraphBuilder:
 * subscribe, notify, submit, propertyMissing, color helpers,
 * and bean/component factory registration helpers.
 */
@Slf4j
trait UtilityMethods {

    // Provided by SceneGraphBuilder
    abstract Stage getPrimaryStage()
    abstract def defer(Closure c)
    abstract void registerFactory(String name, Factory factory)
    abstract void safeRegisterFactory(String name, Factory factory)
    abstract Map getVariables()
    abstract void setVariable(String name, Object value)

    /** Subscribe to an ObservableValue (Consumer-style Closure). */
    def subscribe(ObservableValue observable, Closure subscriber) {
        return observable.subscribe(subscriber as Consumer)
    }

    /** Subscribe to an ObservableValue (Runnable). */
    def subscribe(ObservableValue observable, Runnable subscriber) {
        return observable.subscribe(subscriber)
    }

    /** Show a non-blocking notification. */
    void notify(String message, Duration duration = Duration.seconds(3)) {
        Notification.show(getPrimaryStage(), message, duration)
    }

    /**
     * Show a non-blocking notification with named arguments.
     * Supports:
     *   notify(duration: 2, "Hello")
     *   notify(duration: Duration.seconds(2), "Hello")
     */
    void notify(Map args, String message) {
        def d = args?.duration
        Duration duration
        if (d instanceof Duration) {
            duration = (Duration) d
        } else if (d instanceof Number) {
            duration = Duration.seconds(((Number) d).doubleValue())
        } else {
            duration = Duration.seconds(3)
        }
        Notification.show(getPrimaryStage(), message, duration)
    }

    boolean isFxApplicationThread() { Platform.isFxApplicationThread() }

    def submit(Object wv, Closure c) {
        if (wv == null) return this
        if (wv.class.name != "javafx.scene.web.WebView") {
            // Backward-compatible behavior: invoke immediately
            try {
                c.call(wv)
            } catch (Throwable t) {
                log.error("submit: callback failed ", t)
            }
            return this
        }

        def submitClosure = {
            if (wv.engine.loadWorker.state == Worker.State.SUCCEEDED) {
                c.call(wv)
            } else {
                def listener = new javafx.beans.value.ChangeListener<Worker.State>() {
                    @Override
                    void changed(ObservableValue<? extends Worker.State> observable,
                                 Worker.State oldState, Worker.State newState) {
                        defer {
                            switch (newState) {
                                case Worker.State.SUCCEEDED:
                                    try {
                                        c.call(wv)
                                    } catch (Throwable t) {
                                        log.error("submit: web view callback failed", t)
                                    }
                                    wv.engine.loadWorker.stateProperty().removeListener(this)
                                    break
                                case Worker.State.FAILED:
                                    log.warn(wv.engine.loadWorker.message)
                                    if (wv.engine.loadWorker.exception?.message) {
                                        log.warn(wv.engine.loadWorker.exception.message)
                                    }
                                    wv.engine.loadWorker.stateProperty().removeListener(this)
                                    break
                                case Worker.State.CANCELLED:
                                    log.warn(wv.engine.loadWorker.message)
                                    wv.engine.loadWorker.stateProperty().removeListener(this)
                                    break
                                default:
                                    break
                            }
                        }
                    }
                }
                wv.engine.loadWorker.stateProperty().addListener(listener)
            }
        }

        def safeSubmit = {
            try {
                submitClosure.call()
            } catch (Throwable t) {
                log.error("submit: web view callback failed", t)
            }
        }

        if (Platform.isFxApplicationThread()) {
            safeSubmit.call()
        } else {
            defer safeSubmit
        }
        return this
    }

    def propertyMissing(String name) {
        // 1) Hex colors like "#336699"
        if (name?.startsWith("#")) {
            return Color.web(name)
        }

        // 2) Builder variables
        if (variables != null && variables.containsKey(name)) {
            return variables[name]
        }

        // 3) CSS color names
        try {
            def c = Color.web(name)
            setVariable(name, c)
            setVariable(name.toUpperCase(), c)
            return c
        } catch (Throwable ignored) {
            // fall through
        }

        throw new MissingPropertyException("Unrecognized property: ${name}", name, this.class)
    }

    Color rgb(int r, int g, int b) { Color.rgb(r, g, b) }
    Color rgb(int r, int g, int b, float alpha) { Color.rgb(r, g, b, alpha) }
    Color rgba(int r, int g, int b, float alpha) { rgb(r, g, b, alpha) }
    Color hsb(int hue, float saturation, float brightness, float alpha) { Color.hsb(hue, saturation, brightness, alpha) }
    Color hsb(int hue, float saturation, float brightness) { Color.hsb(hue, saturation, brightness) }

    /** Register a node name that maps to a class with a static build(builder, attrs, body) method OR a no-arg ctor. */
    void registerComponentNode(String name, Class componentClass) {
        registerFactory(name, new ComponentClassFactory(componentClass))
    }

    /** @deprecated use registerComponentNode */
    @Deprecated
    void registerComponent(String name, Class componentClass) {
        registerComponentNode(name, componentClass)
    }

}
