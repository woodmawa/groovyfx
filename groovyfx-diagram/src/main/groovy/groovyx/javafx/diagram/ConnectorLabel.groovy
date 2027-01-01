/*
 * SPDX-License-Identifier: Apache-2.0
 */
package groovyx.javafx.diagram

import groovy.transform.CompileStatic
import javafx.geometry.Point2D
import javafx.scene.control.Label

/**
 * Text beside a connector. It keeps its place relative to the line as the shapes move.
 *
 * {@code position} is how far along the line it belongs, from 0 at the source to 1 at the target.
 */
@CompileStatic
class ConnectorLabel extends Label {

    double position = 0.5d

    /**
     * Set when the user has moved the label: how far its centre is from its point on the line, along
     * the line and across it. Null puts it just clear of the line.
     */
    Point2D offset

    ConnectorLabel() { styleClass.add('diagram-connector-label') }

    ConnectorLabel(String text, double position = 0.5d) {
        this()
        setText(text)
        this.position = position
    }
}
