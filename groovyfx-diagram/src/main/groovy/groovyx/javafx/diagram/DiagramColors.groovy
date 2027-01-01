/*
 * SPDX-License-Identifier: Apache-2.0
 */
package groovyx.javafx.diagram

import groovy.transform.CompileStatic
import groovy.transform.PackageScope
import javafx.scene.Node
import javafx.scene.paint.Color

/** The colours and look an element was given, kept in its inline style beside whatever the application put there. */
@CompileStatic
@PackageScope
class DiagramColors {
    private final Node node
    private String written = ''

    DiagramColors(Node node) { this.node = node }

    /** Colours, or CSS as it stands. Null is left out. */
    void write(Map<String, ?> colours) {
        String own = (node.style ?: '').replace(written, '')
        String next = colours.findAll { it.value != null }.collect { name, value -> "$name: ${value instanceof Color ? css((Color) value) : value};" }.join(' ')
        if (next && own && !own.trim().endsWith(';')) next = '; ' + next
        written = next
        node.style = own + next
    }

    static String css(Color c) {
        String.format(Locale.ROOT, 'rgba(%d, %d, %d, %.3f)', Math.round(c.red * 255), Math.round(c.green * 255), Math.round(c.blue * 255), c.opacity)
    }

    /** Black or white, whichever reads better on this colour. */
    static Color textOn(Color c) {
        if (c == null || c.opacity < 0.5d) return null
        0.299d * c.red + 0.587d * c.green + 0.114d * c.blue > 0.55d ? Color.web('#1f2328') : Color.WHITE
    }

    static Color parse(Object value) {
        value == null || value instanceof Color ? (Color) value : Color.web(value.toString())
    }
}
