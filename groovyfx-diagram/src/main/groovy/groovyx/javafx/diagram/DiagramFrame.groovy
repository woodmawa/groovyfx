/*
 * SPDX-License-Identifier: Apache-2.0
 */
package groovyx.javafx.diagram

import groovy.transform.CompileStatic
import javafx.beans.property.StringProperty
import javafx.geometry.Pos
import javafx.scene.control.Label
import javafx.scene.paint.Color

/**
 * A frame drawn around other shapes, with an optional title.
 *
 * <p>Only its border and title belong to it. Clicks and drops anywhere inside go to whatever is
 * underneath, wherever the frame is in the stacking order.</p>
 */
@CompileStatic
class DiagramFrame extends DiagramShape {

    private static final double BORDER = 4

    private final Label titleLabel = new Label()

    DiagramFrame() {
        styleClass.add('diagram-frame')
        setAlignment(Pos.TOP_LEFT)
        setMouseTransparent(true)   // JavaFX must not offer it clicks meant for a control underneath
        connectable = false
        titleLabel.styleClass.add('diagram-frame-title')
        titleLabel.visibleProperty().bind(titleLabel.textProperty().isNotEmpty())
        getChildren().add(titleLabel)
    }

    DiagramFrame(String title, double x, double y, double width, double height) {
        this()
        setTitle(title)
        setGeometry(new ShapeGeometry(x, y, width, height))
    }

    StringProperty titleProperty() { titleLabel.textProperty() }
    String getTitle() { titleLabel.text }
    void setTitle(String title) { titleLabel.text = title }

    /** Only a tint, so that what is underneath can still be seen. */
    @Override
    protected Color shownFill(Color colour) { colour?.deriveColor(0, 1, 1, 0.3d) }

    /** Whether the point is within the frame, which is not the same as picking the frame up. */
    boolean surrounds(double x, double y) { getBox().contains(x, y) }

    @Override
    boolean hits(double x, double y, double tolerance) {
        double band = Math.max(BORDER, tolerance)
        if (!covers(x, y, band)) return false
        if (!covers(x, y, -band)) return true
        titleLabel.visible && titleLabel.boundsInParent.contains(x - getLayoutX(), y - getLayoutY())
    }
}
