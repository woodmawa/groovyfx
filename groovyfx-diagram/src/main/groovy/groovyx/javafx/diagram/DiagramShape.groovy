/*
 * SPDX-License-Identifier: Apache-2.0
 */
package groovyx.javafx.diagram

import groovy.transform.CompileStatic
import javafx.beans.InvalidationListener
import javafx.beans.property.ObjectProperty
import javafx.beans.property.SimpleObjectProperty
import javafx.css.PseudoClass
import javafx.geometry.BoundingBox
import javafx.geometry.Bounds
import javafx.geometry.Point2D
import javafx.scene.Node
import javafx.scene.layout.StackPane
import javafx.scene.paint.Color

/**
 * A box on a {@link DiagramSurface}. Put any nodes inside it.
 *
 * <p>Its place is {@code layoutX} and {@code layoutY}, in diagram units. A width or height that was
 * never set follows the content, so a box grows with its text until the user resizes that side.</p>
 *
 * <p>For a shape that isn't a plain box, set {@link #outline}, or subclass and override
 * {@link #covers}. Connectors stop at the edge of what it covers.</p>
 */
@CompileStatic
class DiagramShape extends StackPane implements DiagramElement {

    enum Outline { RECTANGLE, ELLIPSE }

    private static final PseudoClass SELECTED = PseudoClass.getPseudoClass('selected')
    private static final PseudoClass ELLIPSE = PseudoClass.getPseudoClass('ellipse')
    private static final double SMALLEST = 20

    /** Places around the edge where a connector end can be pinned, as fractions of the width and height. */
    static final List<Point2D> SIDES = [new Point2D(0.5d, 0d), new Point2D(1d, 0.5d),
                                        new Point2D(0.5d, 1d), new Point2D(0d, 0.5d)].asImmutable()

    private Outline outline = Outline.RECTANGLE
    boolean connectable = true
    boolean movable = true
    boolean sizable = true
    List<Point2D> attachmentPoints = SIDES

    /** Whatever the application wants to remember about the shape, such as the object it stands for. */
    Object subject

    private final ObjectProperty<String> groupId = new SimpleObjectProperty<>(this, 'groupId')
    private boolean chosen
    private final DiagramColors colours = new DiagramColors(this)
    private Color fill, stroke

    DiagramShape() {
        styleClass.add('diagram-shape')
        InvalidationListener resize = { autosize() } as InvalidationListener
        prefWidthProperty().addListener(resize)
        prefHeightProperty().addListener(resize)
    }

    DiagramShape(double x, double y, double width, double height, Node... content) {
        this()
        children.addAll(content)
        setGeometry(new ShapeGeometry(x, y, width, height))
    }

    Outline getOutline() { outline }

    void setOutline(Outline value) {
        outline = value
        pseudoClassStateChanged(ELLIPSE, value == Outline.ELLIPSE)
    }

    ShapeGeometry getGeometry() {
        new ShapeGeometry(getLayoutX(), getLayoutY(), getPrefWidth(), getPrefHeight())
    }

    void setGeometry(ShapeGeometry to) {
        setLayoutX(to.x())
        setLayoutY(to.y())
        setPrefWidth(to.width())
        setPrefHeight(to.height())
        autosize()
    }

    /** The space the shape takes up now, in diagram units. */
    Bounds getBox() { new BoundingBox(getLayoutX(), getLayoutY(), getWidth(), getHeight()) }

    Point2D getCentre() { pointAt(new Point2D(0.5d, 0.5d)) }

    /** The point of the diagram at these fractions of the width and height. */
    Point2D pointAt(Point2D fraction) {
        new Point2D(getLayoutX() + getWidth() * fraction.x, getLayoutY() + getHeight() * fraction.y)
    }

    /** Whether the shape's body is at this point, allowing for {@code tolerance} around it. */
    boolean covers(double x, double y, double tolerance) {
        double rx = getWidth() / 2 + tolerance, ry = getHeight() / 2 + tolerance
        if (rx <= 0 || ry <= 0) return false
        Point2D c = getCentre()
        double dx = (x - c.x) / rx, dy = (y - c.y) / ry
        outline == Outline.ELLIPSE ? dx * dx + dy * dy <= 1 : Math.abs(dx) <= 1 && Math.abs(dy) <= 1
    }

    @Override
    boolean hits(double x, double y, double tolerance) { covers(x, y, 0) }

    /**
     * Where a connector dropped at this point should be pinned, as fractions of the width and height.
     * Null leaves the end free to slide around the edge as the shapes move.
     */
    Point2D anchorAt(double x, double y, double tolerance) {
        attachmentPoints.find { Point2D p -> pointAt(p).distance(x, y) <= tolerance }
    }

    /** The colour inside, or null to leave it to the stylesheet. Text turns dark or light to suit. */
    Color getFill() { fill }
    void setFill(Color colour) { fill = colour; writeColours() }

    @Override Color getStroke() { stroke }
    @Override void setStroke(Color colour) { stroke = colour; writeColours() }

    private void writeColours() {
        Color inside = shownFill(fill)
        colours.write(['-diagram-fill': inside, '-fx-text-background-color': DiagramColors.textOn(inside), '-diagram-line': stroke])
    }

    /** What the shape draws for this fill. */
    protected Color shownFill(Color colour) { colour }

    ObjectProperty<String> groupIdProperty() { groupId }
    String getGroupId() { groupId.get() }
    void setGroupId(String id) { groupId.set(id) }

    @Override boolean isSelected() { chosen }

    @Override
    void setSelected(boolean selected) {
        chosen = selected
        pseudoClassStateChanged(SELECTED, selected)
    }

    @Override protected double computeMinWidth(double height) { SMALLEST }
    @Override protected double computeMinHeight(double width) { SMALLEST }
}
