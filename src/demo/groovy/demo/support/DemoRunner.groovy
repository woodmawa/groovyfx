package demo.support

import javafx.application.Platform
import javafx.embed.swing.SwingFXUtils
import javafx.event.ActionEvent
import javafx.scene.Node
import javafx.scene.control.Labeled
import javafx.stage.Window

import javax.imageio.ImageIO

/**
 * Runs any demo by name, and can save a picture of every window it opens.
 *
 * Used by the {@code runDemo} Gradle task:
 * <pre>
 *   gradlew runDemo -Pdemo=CardDemo
 *   gradlew runDemo -Pdemo=PopoverDemo -Psnapshots=build/demo-snapshots "-Pfire=Open details"
 * </pre>
 * {@code fire} takes comma separated button captions or CSS selectors that start with a dot. Each
 * match is pressed before the picture is taken.
 */
class DemoRunner {

    private static final List<String> PACKAGES = ['', 'demo.components.', 'demo.', 'examples.']

    static void main(String[] args) {
        def demo = find(args[0])
        def snapshots = System.getProperty('demo.snapshots')
        if (snapshots) {
            Thread.startDaemon('demo-snapshots') { takeSnapshots(demo.simpleName, new File(snapshots)) }
        }
        demo.getMethod('main', String[]).invoke(null, [[] as String[]] as Object[])
    }

    private static Class find(String name) {
        for (prefix in PACKAGES) {
            try {
                return Class.forName(prefix + name)
            } catch (ClassNotFoundException ignored) {
                // try the next package
            }
        }
        throw new IllegalArgumentException("No demo called '$name'")
    }

    private static void takeSnapshots(String name, File dir) {
        int status = 0
        try {
            waitForWindow()
            sleep(Long.getLong('demo.delay', 1500L))
            System.getProperty('demo.fire', '').tokenize(',').each { selector ->
                // not waited for: the action may open a dialog that blocks until it is closed
                Platform.runLater { nodes(selector.trim()).each { fire(it) } }
                sleep(700)
            }
            onFx { save(name, dir) }
        } catch (Throwable t) {
            t.printStackTrace()
            status = 1
        }
        System.exit(status)
    }

    private static void waitForWindow() {
        def deadline = System.currentTimeMillis() + 20_000
        while (System.currentTimeMillis() < deadline) {
            try {
                if (onFx { Window.windows.any { it.showing } }) return
            } catch (IllegalStateException ignored) {
                // toolkit not started yet
            }
            sleep(200)
        }
        throw new IllegalStateException('The demo opened no window within 20 seconds')
    }

    private static List<Node> nodes(String selector) {
        def css = selector.startsWith('.')
        def found = new ArrayList<Window>(Window.windows).collectMany { it.scene?.root?.lookupAll(css ? selector : '*') ?: [] }
        if (!css) found = found.findAll { it instanceof Labeled && it.text == selector }
        if (!found) System.err.println("DEMO: nothing matches '$selector'")
        found as List<Node>
    }

    private static void fire(Node node) {
        node.requestFocus()
        if (node.metaClass.respondsTo(node, 'fire')) node.fire()
        else node.fireEvent(new ActionEvent())
    }

    private static void save(String name, File dir) {
        dir.mkdirs()
        Window.windows.findAll { it.showing && it.scene }.eachWithIndex { window, i ->
            def file = new File(dir, i ? "${name}-${i}.png" : "${name}.png")
            ImageIO.write(SwingFXUtils.fromFXImage(window.scene.snapshot(null), null), 'png', file)
            println "DEMO: saved $file"
        }
    }

    private static <T> T onFx(Closure<T> work) {
        def task = new java.util.concurrent.FutureTask<T>(work)
        Platform.runLater(task)
        task.get(15, java.util.concurrent.TimeUnit.SECONDS)
    }
}
