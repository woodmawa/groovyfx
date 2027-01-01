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
import javafx.scene.layout.Region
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
    private DiagramLook look = DiagramLook.DEFAULT
    private Map<String, Object> options = [:].asImmutable() as Map<String, Object>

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
        writeLook()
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
        if (outline == Outline.ELLIPSE) return dx * dx + dy * dy <= 1
        if (Math.abs(dx) > 1 || Math.abs(dy) > 1) return false
        double round = look.corner == null || !hasCorners() ? 0 : Math.min(look.corner + tolerance, Math.min(rx, ry))
        double inX = Math.abs(x - c.x) - (rx - round), inY = Math.abs(y - c.y) - (ry - round)
        round <= 0 || inX <= 0 || inY <= 0 || inX * inX + inY * inY <= round * round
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
    void setFill(Color colour) { fill = colour; writeLook() }

    @Override Color getStroke() { stroke }
    @Override void setStroke(Color colour) { stroke = colour; writeLook() }

    @Override DiagramLook getLook() { look }
    @Override void setLook(DiagramLook to) { look = to ?: DiagramLook.DEFAULT; writeLook() }

    /** Settings of the application's own for this shape, such as which parts to show. They are undone and saved with it. */
    Map<String, Object> getOptions() { options }

    /** Plain values that can be written as JSON. */
    void setOptions(Map<String, Object> to) {
        Map<String, Object> next = (to ?: [:]).findAll { it.value != null } as Map<String, Object>
        if (next == options) return
        options = next.asImmutable()
        optionsChanged()
    }

    /** For subclasses that draw themselves by their options. */
    protected void optionsChanged() {}

    /** Whether the look's corner means anything here. */
    boolean hasCorners() { outline == Outline.RECTANGLE }

    /** Whether the lettering is on the fill, and so has to stand out from it. */
    protected boolean isTextInside() { true }

    private void writeLook() {
        Color inside = shownFill(fill)
        Map<String, Object> css = ['-diagram-fill': (Object) inside, '-diagram-line': stroke,
                '-fx-text-background-color': look.textColour ?: (isTextInside() ? DiagramColors.textOn(look.fadeTo == null || inside == null ? inside : inside.interpolate(look.fadeTo, 0.5d)) : null)]
        // The outline takes its colour from the lettering, unless the lettering was given one of its own
        if (look.textColour != null && stroke == null) css['-diagram-line'] = NORMAL_TEXT
        css.putAll(look.textStyle())
        css['-diagram-paint'] = look.paint(inside)
        css.putAll(borderStyle())
        colours.write(css)
    }

    private static final String NORMAL_TEXT = 'ladder(-fx-background, -fx-light-text-color 45%, -fx-dark-text-color 46%)'

    /** The line and corners of the look as CSS. For a shape that draws its own outline this is empty, and it overrides {@link #setLook}. */
    protected Map<String, Object> borderStyle() {
        Map<String, Object> css = [:]
        if (look.lineWidth != null) css['-fx-border-width'] = look.lineWidth
        if (look.lineStyle != null) css['-fx-border-style'] = borderCss(look.lineStyle, look.lineWidth ?: 1d)
        if (look.corner != null && hasCorners()) {
            css['-fx-border-radius'] = look.corner
            css['-fx-background-radius'] = look.corner
        }
        css
    }

    protected static String borderCss(DiagramLook.LineStyle style, double width) {
        style == DiagramLook.LineStyle.SOLID ? 'solid inside' : "segments(${style.dashesFor(width).join(', ')}) inside line-cap ${style == DiagramLook.LineStyle.DOTTED ? 'round' : 'butt'}"
    }

    /** The colour seen inside now, whether it is the shape's own or the stylesheet's. Never null. */
    Color getShownColour() { fill ?: colourOf(this) ?: Color.WHITE }

    protected static Color colourOf(Region part) {
        javafx.scene.paint.Paint paint = part.background?.fills ? part.background.fills[-1].fill : null
        paint instanceof Color && ((Color) paint).opacity > 0 ? (Color) paint : null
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
