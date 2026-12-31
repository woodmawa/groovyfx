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
import groovyx.javafx.animation.TargetHolder
import groovyx.javafx.event.GroovyEventHandler
import groovyx.javafx.factory.*
import groovyx.javafx.factory.animation.*
import javafx.animation.*
import javafx.beans.InvalidationListener
import javafx.beans.value.ChangeListener
import javafx.util.Duration

/**
 * Trait providing animation, binding, threading, and event-handler factory registrations.
 */
trait AnimationRegistrations {

    abstract void registerFactory(String name, Factory factory)
    abstract void safeRegisterFactory(String name, Factory factory)
    abstract void registerExplicitMethod(String name, Closure method)
    abstract def defer(Closure c)
    abstract void notify(String message, Duration duration)
    abstract void notify(Map args, String message)

    void registerTransition() {
        registerFactory "fadeTransition", new TransitionFactory(FadeTransition)
        registerFactory "fillTransition", new TransitionFactory(FillTransition)
        registerFactory "parallelTransition", new TransitionFactory(ParallelTransition)
        registerFactory "pauseTransition", new TransitionFactory(PauseTransition)
        registerFactory "rotateTransition", new TransitionFactory(RotateTransition)
        registerFactory "scaleTransition", new TransitionFactory(ScaleTransition)
        registerFactory "translateTransition", new TransitionFactory(TranslateTransition)
        registerFactory "sequentialTransition", new TransitionFactory(SequentialTransition)
        registerFactory "pathTransition", new TransitionFactory(PathTransition)
        registerFactory "strokeTransition", new TransitionFactory(StrokeTransition)
        registerFactory "transition", new TransitionFactory(Transition)

        TimelineFactory tf = new TimelineFactory(Timeline)
        registerFactory "timeline", tf

        KeyFrameFactory kf = new KeyFrameFactory(KeyFrameWrapper)
        tf.registerFactory "at", kf

        KeyValueFactory kvf = new KeyValueFactory(TargetHolder)
        kf.registerFactory "change", kvf
        kvf.registerFactory "to", new KeyValueSubFactory(Object)
        kvf.registerFactory "tween", new KeyValueSubFactory(Interpolator)

        registerFactory "onFinished", new ClosureHandlerFactory(GroovyEventHandler)
    }

    void registerBinding() {
        BindFactory bf = new BindFactory()
        registerFactory "bind", bf

        registerFactory "onChange", new ChangeFactory(ChangeListener)
        registerFactory "onInvalidate", new ChangeFactory(InvalidationListener)
    }

    void registerThreading() {
        registerExplicitMethod "defer", this.&defer

        // IMPORTANT:
        // MethodClosure resolution can be ambiguous with overloads.
        // Use a dispatcher closure so "notify" works for both call styles:
        //   notify("msg")
        //   notify("msg", Duration.seconds(2))
        //   notify(duration: 2, "msg")
        registerExplicitMethod "notify", { Object... a ->
            if (a == null || a.length == 0) return null
            if (a.length == 1) {
                def x = a[0]
                if (x instanceof Map) return null // invalid form alone
                return notify(String.valueOf(x))
            }
            if (a.length == 2) {
                def first = a[0]
                def second = a[1]
                if (first instanceof Map) {
                    return notify((Map) first, String.valueOf(second))
                }
                if (second instanceof Duration) {
                    return notify(String.valueOf(first), (Duration) second)
                }
                if (second instanceof Number) {
                    return notify(String.valueOf(first), Duration.seconds(((Number) second).doubleValue()))
                }
                // fallback
                return notify(String.valueOf(first))
            }
            // Ignore extras
            return notify(String.valueOf(a[0]))
        }
    }

    void registerEventHandlers() {
        ClosureHandlerFactory eh = new ClosureHandlerFactory(GroovyEventHandler)
        for (property in AbstractNodeFactory.nodeEvents) {
            registerFactory property, eh
        }
    }
}
