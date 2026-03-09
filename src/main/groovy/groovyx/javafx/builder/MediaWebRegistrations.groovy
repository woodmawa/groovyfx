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
import groovyx.javafx.event.GroovyCallback
import groovyx.javafx.event.GroovyEventHandler
import groovyx.javafx.factory.*

/**
 * Trait providing optional media and web factory registrations for SceneGraphBuilder.
 * Both registerMedia() and registerWeb() are silently skipped when the relevant
 * JavaFX modules (javafx-media, javafx-web) are not on the module path.
 */
@Slf4j
trait MediaWebRegistrations {

    abstract void registerFactory(String name, Factory factory)
    abstract void safeRegisterFactory(String name, Factory factory)

    private static Class tryLoadClass(String fqcn) {
        try {
            def cl = Thread.currentThread().contextClassLoader ?: MediaWebRegistrations.class.classLoader
            return (Class) Class.forName(fqcn, false, cl)
        } catch (Throwable ignored) {
            return null
        }
    }

    void registerWeb() {
        Class<?> webViewClass = tryLoadClass("javafx.scene.web.WebView")
        Class<?> htmlEditorClass = tryLoadClass("javafx.scene.web.HTMLEditor")
        if (webViewClass == null || htmlEditorClass == null) {
            log.info("javafx-web not present; skipping WebView/HTMLEditor DSL registration")
            return
        }

        registerFactory "webView", new WebFactory(webViewClass)
        registerFactory "htmlEditor", new WebFactory(htmlEditorClass)

        registerFactory "onLoad", new ClosureHandlerFactory(GroovyEventHandler)
        registerFactory "onError", new ClosureHandlerFactory(GroovyEventHandler)
        registerFactory "onAlert", new ClosureHandlerFactory(GroovyEventHandler)
        registerFactory "onResized", new ClosureHandlerFactory(GroovyEventHandler)
        registerFactory "onVisibilityChanged", new ClosureHandlerFactory(GroovyEventHandler)
        registerFactory "createPopupHandler", new ClosureHandlerFactory(GroovyCallback)
        registerFactory "confirmHandler", new ClosureHandlerFactory(GroovyCallback)
        registerFactory "promptHandler", new ClosureHandlerFactory(GroovyCallback)
    }

    void registerMedia() {
        Class<?> mediaViewClass = tryLoadClass("javafx.scene.media.MediaView")
        Class<?> mediaPlayerClass = tryLoadClass("javafx.scene.media.MediaPlayer")
        if (mediaViewClass == null || mediaPlayerClass == null) {
            log.info("javafx-media not present; skipping MediaView/MediaPlayer DSL registration")
            return
        }

        Class mv = tryLoadClass("javafx.scene.media.MediaView")
        Class mp = tryLoadClass("javafx.scene.media.MediaPlayer")
        if (mv == null || mp == null) return

        registerFactory "mediaView", new MediaViewFactory(mv)
        registerFactory "mediaPlayer", new MediaPlayerFactory(mp)
    }
}
