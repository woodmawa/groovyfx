package groovyx.javafx.test

import javafx.application.Platform
import org.spockframework.runtime.extension.IGlobalExtension

/**
 * Starts the JavaFX toolkit once, before any spec runs.
 *
 * All specs share one JVM. A spec that touches a Control before the toolkit is up
 * leaves javafx.scene.control.Control permanently uninitialised for every later spec.
 */
class FxToolkitExtension implements IGlobalExtension {

    @Override
    void start() {
        FxTestSupport.ensureStarted()
        // A spec that closes its last window must not shut the toolkit down for the rest.
        Platform.implicitExit = false
    }
}
