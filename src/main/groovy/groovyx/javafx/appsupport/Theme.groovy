/*
 * SPDX-License-Identifier: Apache-2.0
 */
package groovyx.javafx.appsupport

import groovy.transform.CompileStatic
import groovyx.javafx.GroovyFX
import javafx.collections.ObservableList
import javafx.scene.Scene

/**
 * The default look of the GroovyFX components.
 *
 * <p>{@code scene { }} installs it for you; pass {@code scene(defaultStylesheet: false)} to do
 * without, or {@code scene(theme: 'dark')} to start dark. A scene you build yourself needs
 * {@link #install(Scene)}.</p>
 *
 * <p>The stylesheets go in front of the application's own, so those always win.</p>
 */
@CompileStatic
final class Theme {

    static final String STYLESHEET = GroovyFX.getResource('/groovyx/javafx/groovyfx.css').toExternalForm()
    static final String DARK_STYLESHEET = GroovyFX.getResource('/groovyx/javafx/groovyfx-dark.css').toExternalForm()

    private Theme() {}

    static void install(Scene scene) {
        installInto(scene.stylesheets)
    }

    static boolean isDark(Scene scene) {
        scene.stylesheets.contains(DARK_STYLESHEET)
    }

    static void setDark(Scene scene, boolean dark) {
        install(scene)
        if (dark == isDark(scene)) return
        if (dark) scene.stylesheets.add(scene.stylesheets.indexOf(STYLESHEET) + 1, DARK_STYLESHEET)
        else scene.stylesheets.remove(DARK_STYLESHEET)
    }

    /**
     * Give a dialog or other separate window the look of the scene it belongs to.
     * Popups don't need this: JavaFX hands them their owner's stylesheets.
     */
    static void copy(Scene from, ObservableList<String> to) {
        if (from != null) to.setAll(from.stylesheets)
        else installInto(to)
    }

    private static void installInto(ObservableList<String> stylesheets) {
        if (!stylesheets.contains(STYLESHEET)) stylesheets.add(0, STYLESHEET)
    }
}
