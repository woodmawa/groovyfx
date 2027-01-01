/*
 * SPDX-License-Identifier: Apache-2.0
 */
package groovyx.javafx.diagram

import groovy.transform.CompileStatic
import javafx.beans.property.StringProperty
import javafx.geometry.Pos
import javafx.scene.control.Label
import javafx.scene.paint.Color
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

    @Override Color getShownColour() { fill ?: (paper.fill instanceof Color ? (Color) paper.fill : Color.WHITE) }

    @Override boolean hasCorners() { false }
    @Override protected Map<String, Object> borderStyle() { [:] }

    /** The paper is a path, so its line is set there. */
    @Override
    void setLook(DiagramLook look) {
        super.setLook(look)
        double width = getLook().lineWidth ?: 1d
        [paper, flap].each { Path p -> p.strokeWidth = width }
        paper.strokeDashArray.setAll(getLook().lineStyle?.dashesFor(width) ?: [] as List<Double>)
        requestLayout()
    }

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
        // Half the line's width in, so that the outline is crisp and inside the box
        double edge = (getLook().lineWidth ?: 1d) / 2, right = getWidth() - edge, bottom = getHeight() - edge, fold = foldSize()
        paper.elements.setAll(new MoveTo(edge, edge), new LineTo(right - fold, edge), new LineTo(right, edge + fold),
                new LineTo(right, bottom), new LineTo(edge, bottom), new ClosePath())
        flap.elements.setAll(new MoveTo(right - fold, edge), new LineTo(right - fold, edge + fold),
                new LineTo(right, edge + fold), new ClosePath())
    }
}
