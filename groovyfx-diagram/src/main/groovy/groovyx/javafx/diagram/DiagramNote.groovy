/*
 * SPDX-License-Identifier: Apache-2.0
 */
package groovyx.javafx.diagram

import groovy.transform.CompileStatic
import javafx.beans.property.StringProperty
import javafx.geometry.Pos
import javafx.scene.control.Label
import javafx.scene.shape.ClosePath
import javafx.scene.shape.LineTo
import javafx.scene.shape.MoveTo
import javafx.scene.shape.Path

/** A note: paper with its top right corner folded over, and text that wraps to fit. */
@CompileStatic
class DiagramNote extends DiagramShape {

    /** How much of the corner is folded. It stays this size when the note is resized. */
    static final double FOLD = 14

    private final Path paper = new Path()
    private final Path flap = new Path()
    private final Label label = new Label()

    DiagramNote() {
        styleClass.add('diagram-note')
        setAlignment(Pos.TOP_LEFT)
        paper.styleClass.add('diagram-note-paper')
        flap.styleClass.add('diagram-note-flap')
        [paper, flap].each { Path p ->
            p.managed = false
            p.mouseTransparent = true
        }
        label.wrapText = true
        label.styleClass.add('diagram-note-text')
        label.managedProperty().bind(label.textProperty().isNotEmpty())
        getChildren().addAll(paper, flap, label)
    }

    DiagramNote(String text, double x, double y, double width, double height) {
        this()
        setText(text)
        setGeometry(new ShapeGeometry(x, y, width, height))
    }

    StringProperty textProperty() { label.textProperty() }
    String getText() { label.text }
    void setText(String text) { label.text = text }

    private double foldSize() { Math.min(FOLD, Math.min(getWidth(), getHeight()) / 2) }

    /** The cut corner is not part of the note, so connectors stop at the fold. */
    @Override
    boolean covers(double x, double y, double tolerance) {
        if (!super.covers(x, y, tolerance)) return false
        double fromRight = getLayoutX() + getWidth() - x, fromTop = y - getLayoutY()
        fromRight + fromTop >= foldSize() - tolerance * Math.sqrt(2d)
    }

    @Override
    protected void layoutChildren() {
        super.layoutChildren()
        // Half a unit in, so that the outline is crisp and inside the box
        double right = getWidth() - 0.5d, bottom = getHeight() - 0.5d, fold = foldSize()
        paper.elements.setAll(new MoveTo(0.5d, 0.5d), new LineTo(right - fold, 0.5d), new LineTo(right, 0.5d + fold),
                new LineTo(right, bottom), new LineTo(0.5d, bottom), new ClosePath())
        flap.elements.setAll(new MoveTo(right - fold, 0.5d), new LineTo(right - fold, 0.5d + fold),
                new LineTo(right, 0.5d + fold), new ClosePath())
    }
}
