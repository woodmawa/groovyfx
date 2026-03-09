package groovyx.javafx.test

import groovyx.javafx.SceneGraphBuilder
import spock.lang.Specification

/**
 * Base Spock specification for GroovyFX component tests that do not require
 * a live JavaFX Application Thread.
 *
 * <p>Provides a fresh {@link SceneGraphBuilder} for each test so that factory
 * lookups and builder state are isolated. Sub-classes may call
 * {@link #build(Closure)} to construct a node tree via the DSL.</p>
 *
 * <p>For tests that require a real JavaFX thread (rendering, CSS, focus),
 * consider using TestFX {@code ApplicationTest} directly.</p>
 *
 * <pre>{@code
 * class MyComponentSpec extends GroovyFXSpec {
 *     def "label renders text"() {
 *         when:
 *         def node = build { label("Hello") }
 *
 *         then:
 *         node.text == "Hello"
 *     }
 * }
 * }</pre>
 */
abstract class GroovyFXSpec extends Specification {

    SceneGraphBuilder builder

    def setup() {
        builder = new SceneGraphBuilder()
    }

    def cleanup() {
        builder = null
    }

    /**
     * Build a node tree via the DSL and return the root node.
     * Runs synchronously (no JavaFX thread required for pure DSL construction).
     */
    Object build(@DelegatesTo(SceneGraphBuilder) Closure cl) {
        builder.build(cl)
    }
}
