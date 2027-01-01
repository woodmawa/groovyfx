/*
 * SPDX-License-Identifier: Apache-2.0
 */
package groovyx.javafx.diagram

import groovy.transform.CompileStatic
import groovy.transform.PackageScope
import javafx.beans.InvalidationListener
import javafx.beans.property.ObjectProperty
import javafx.beans.property.SimpleObjectProperty
import javafx.beans.value.ChangeListener
import javafx.css.PseudoClass
import javafx.geometry.Point2D
import javafx.scene.Group
import javafx.scene.Node
import javafx.scene.paint.Color
import javafx.scene.shape.ClosePath
import javafx.scene.shape.LineTo
import javafx.scene.shape.MoveTo
import javafx.scene.shape.Path
import javafx.scene.transform.Affine

/**
 * A line between two shapes that follows them as they move.
 *
 * <p>An end slides around the edge of its shape unless an anchor pins it to one point, given as
 * fractions of the shape's width and height. {@code bends} are points the line must pass through.</p>
 */
@CompileStatic
class DiagramConnector extends Group implements DiagramElement {

    enum Routing { STRAIGHT, ORTHOGONAL }

    /** What is drawn at an end of the line. */
    enum Mark { NONE, ARROW, TRIANGLE, FILLED_TRIANGLE, DIAMOND, FILLED_DIAMOND }

    private static final PseudoClass SELECTED = PseudoClass.getPseudoClass('selected')

    private final ObjectProperty<DiagramShape> source = new SimpleObjectProperty<>(this, 'source')
    private final ObjectProperty<DiagramShape> target = new SimpleObjectProperty<>(this, 'target')
    private final ObjectProperty<Point2D> sourceAnchor = new SimpleObjectProperty<>(this, 'sourceAnchor')
    private final ObjectProperty<Point2D> targetAnchor = new SimpleObjectProperty<>(this, 'targetAnchor')
    private final ObjectProperty<List<Point2D>> bends = new SimpleObjectProperty<>(this, 'bends', [] as List<Point2D>)
    private final ObjectProperty<Routing> routing = new SimpleObjectProperty<>(this, 'routing', Routing.STRAIGHT)
    private final ObjectProperty<Mark> sourceMark = new SimpleObjectProperty<>(this, 'sourceMark', Mark.NONE)
    private final ObjectProperty<Mark> targetMark = new SimpleObjectProperty<>(this, 'targetMark', Mark.NONE)

    /** Whatever the application wants to remember about the connector. */
    Object subject

    private final Path line = new Path()
    private final Path startMark = new Path()
    private final Path endMark = new Path()
    private final Group labelLayer = new Group()
    private List<Point2D> points = []
    private boolean chosen
    private final DiagramColors colours = new DiagramColors(this)
    private Color stroke
    private DiagramLook look = DiagramLook.DEFAULT
    private boolean dashed

    private final ChangeListener<Object> update = { a, b, c -> reroute() } as ChangeListener<Object>

    DiagramConnector() {
        styleClass.add('diagram-connector')
        line.styleClass.add('diagram-connector-line')
        getChildren().addAll(line, startMark, endMark, labelLayer)
        setMouseTransparent(true)   // the surface decides what a click on a line means
        source.addListener({ a, DiagramShape was, DiagramShape now -> follow(was, now) } as ChangeListener<DiagramShape>)
        target.addListener({ a, DiagramShape was, DiagramShape now -> follow(was, now) } as ChangeListener<DiagramShape>)
        [sourceAnchor, targetAnchor, bends, routing, sourceMark, targetMark].each {
            ((ObjectProperty) it).addListener({ reroute() } as InvalidationListener)
        }
    }

    DiagramConnector(DiagramShape source, DiagramShape target) {
        this()
        setSource(source)
        setTarget(target)
    }

    private void follow(DiagramShape was, DiagramShape now) {
        // A connector from a shape to itself listens once, so only let go when neither end is left
        if (was != null && !was.is(getSource()) && !was.is(getTarget())) watched(was).each { it.removeListener(update) }
        if (now != null) watched(now).each { it.removeListener(update); it.addListener(update) }
        reroute()
    }

    private static List<javafx.beans.value.ObservableValue> watched(DiagramShape shape) {
        [shape.layoutXProperty(), shape.layoutYProperty(), shape.widthProperty(), shape.heightProperty()] as List<javafx.beans.value.ObservableValue>
    }

    /** The corners of the line as drawn, from the source to the target. */
    List<Point2D> getPoints() { points }

    /** Draw the line again. Needed only after changing something the connector cannot see for itself. */
    void reroute() {
        if (getSource() == null || getTarget() == null) return
        points = Lines.route(this).asImmutable()
        line.elements.setAll(points.withIndex().collect { Point2D p, int i ->
            i == 0 ? new MoveTo(p.x, p.y) : new LineTo(p.x, p.y)
        })
        mark(startMark, getSourceMark(), points[0], points[1])
        mark(endMark, getTargetMark(), points[-1], points[-2])
        placeLabels()
    }

    private static void mark(Path path, Mark mark, Point2D tip, Point2D from) {
        path.visible = mark != Mark.NONE
        if (!path.visible) return
        boolean diamond = mark in [Mark.DIAMOND, Mark.FILLED_DIAMOND]
        path.elements.setAll(new MoveTo(-11, -5), new LineTo(0, 0), new LineTo(-11, 5))
        if (diamond) path.elements.setAll(new MoveTo(0, 0), new LineTo(-8, -5), new LineTo(-16, 0), new LineTo(-8, 5))
        if (mark != Mark.ARROW) path.elements.add(new ClosePath())
        path.styleClass.setAll('diagram-connector-mark',
                mark == Mark.ARROW ? 'open' : mark in [Mark.FILLED_TRIANGLE, Mark.FILLED_DIAMOND] ? 'filled' : 'hollow')
        Affine place = new Affine()
        place.appendTranslation(tip.x, tip.y)
        place.appendRotation(Math.toDegrees(Math.atan2(tip.y - from.y, tip.x - from.x)))
        path.transforms.setAll(place)
    }

    // ---- labels

    List<ConnectorLabel> getLabels() { labelLayer.children.collect { Node n -> (ConnectorLabel) n } }

    ConnectorLabel addLabel(ConnectorLabel label) {
        labelLayer.children.add(label)
        label.layoutBoundsProperty().addListener({ placeLabels() } as InvalidationListener)
        placeLabels()
        label
    }

    ConnectorLabel addLabel(String text, double position = 0.5d) { addLabel(new ConnectorLabel(text, position)) }

    void removeLabel(ConnectorLabel label) { labelLayer.children.remove(label) }

    void placeLabels() {
        if (points.isEmpty()) return
        labels.each { ConnectorLabel label ->
            List<Point2D> spot = Lines.pointAndDirection(points, label.position)
            Point2D along = spot[1], across = new Point2D(-along.y, along.x), centre
            double w = label.layoutBounds.width, h = label.layoutBounds.height
            if (label.offset != null) {
                centre = spot[0].add(along.multiply(label.offset.x)).add(across.multiply(label.offset.y))
            } else {
                // above a level line, to the right of an upright one
                if (across.y > 0.001d || (Math.abs(across.y) <= 0.001d && across.x < 0)) across = across.multiply(-1)
                centre = spot[0].add(across.multiply(3 + Math.abs(across.x) * w / 2 + Math.abs(across.y) * h / 2))
            }
            label.relocate(centre.x - w / 2, centre.y - h / 2)
        }
    }

    /** The offset that puts the centre of the label at this point of the diagram. */
    Point2D offsetFor(ConnectorLabel label, Point2D centre) {
        List<Point2D> spot = Lines.pointAndDirection(points, label.position)
        Point2D away = centre.subtract(spot[0]), along = spot[1]
        new Point2D(away.dotProduct(along), away.dotProduct(-along.y, along.x))
    }

    /** Where a new bend at this point belongs among the others. */
    @PackageScope
    int bendIndexAt(Point2D p) {
        double here = Lines.positionOf(p, points)
        getBends().count { Point2D b -> Lines.positionOf(b, points) < here } as int
    }

    // ---- selection

    @Override
    boolean hits(double x, double y, double tolerance) {
        !points.isEmpty() && Lines.distance(new Point2D(x, y), points) <= tolerance
    }

    @Override boolean isSelected() { chosen }

    @Override
    void setSelected(boolean selected) {
        chosen = selected
        pseudoClassStateChanged(SELECTED, selected)
    }

    // ---- properties

    ObjectProperty<DiagramShape> sourceProperty() { source }
    DiagramShape getSource() { source.get() }
    void setSource(DiagramShape shape) { source.set(shape) }

    ObjectProperty<DiagramShape> targetProperty() { target }
    DiagramShape getTarget() { target.get() }
    void setTarget(DiagramShape shape) { target.set(shape) }

    ObjectProperty<Point2D> sourceAnchorProperty() { sourceAnchor }
    Point2D getSourceAnchor() { sourceAnchor.get() }
    void setSourceAnchor(Point2D fraction) { sourceAnchor.set(fraction) }

    ObjectProperty<Point2D> targetAnchorProperty() { targetAnchor }
    Point2D getTargetAnchor() { targetAnchor.get() }
    void setTargetAnchor(Point2D fraction) { targetAnchor.set(fraction) }

    ObjectProperty<List<Point2D>> bendsProperty() { bends }
    List<Point2D> getBends() { bends.get() }
    void setBends(List<Point2D> points) { bends.set((points ?: []).asImmutable() as List<Point2D>) }

    ObjectProperty<Routing> routingProperty() { routing }
    Routing getRouting() { routing.get() }
    void setRouting(Routing value) { routing.set(value) }

    ObjectProperty<Mark> sourceMarkProperty() { sourceMark }
    Mark getSourceMark() { sourceMark.get() }
    void setSourceMark(Mark mark) { sourceMark.set(mark) }

    ObjectProperty<Mark> targetMarkProperty() { targetMark }
    Mark getTargetMark() { targetMark.get() }
    void setTargetMark(Mark mark) { targetMark.set(mark) }

    @Override Color getStroke() { stroke }

    @Override
    void setStroke(Color colour) {
        stroke = colour
        writeLook()
    }

    @Override DiagramLook getLook() { look }
    @Override void setLook(DiagramLook to) { look = to ?: DiagramLook.DEFAULT; writeLook() }

    private void writeLook() {
        Map<String, Object> css = ['-diagram-line': (Object) stroke, '-diagram-text': look.textColour]
        css.putAll(look.textStyle())
        colours.write(css)
        String width = look.lineWidth == null ? '' : "-fx-stroke-width: $look.lineWidth;"
        [line, startMark, endMark].each { Path p -> p.style = width }
        writeDashes()
    }

    private void writeDashes() {
        line.strokeDashArray.setAll(look.lineStyle != null ? look.lineStyle.dashesFor(look.lineWidth ?: 1d) : dashed ? [7d, 4d] : [] as List<Double>)
    }

    /** Whether the line is dashed by nature. A line style in the look goes before it. */
    boolean isDashed() { dashed }
    void setDashed(boolean dashed) { this.dashed = dashed; writeDashes() }
}
