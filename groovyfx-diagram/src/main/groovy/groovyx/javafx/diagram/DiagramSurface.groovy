/*
 * SPDX-License-Identifier: Apache-2.0
 */
package groovyx.javafx.diagram

import groovy.transform.CompileStatic
import groovy.transform.PackageScope
import groovyx.javafx.appsupport.Action
import groovyx.javafx.appsupport.UndoManager
import groovyx.javafx.components.PaletteView
import javafx.beans.InvalidationListener
import javafx.beans.property.BooleanProperty
import javafx.beans.property.ReadOnlyIntegerProperty
import javafx.beans.property.ReadOnlyIntegerWrapper
import javafx.beans.property.DoubleProperty
import javafx.beans.property.ReadOnlyBooleanProperty
import javafx.beans.property.SimpleBooleanProperty
import javafx.beans.property.SimpleDoubleProperty
import javafx.collections.FXCollections
import javafx.collections.ListChangeListener
import javafx.collections.ObservableList
import javafx.geometry.BoundingBox
import javafx.geometry.Bounds
import javafx.geometry.Orientation
import javafx.geometry.Point2D
import javafx.scene.AccessibleRole
import javafx.scene.Group
import javafx.scene.Cursor
import javafx.scene.paint.Color
import javafx.scene.Node
import javafx.scene.control.ScrollBar
import javafx.scene.input.DataFormat
import javafx.scene.input.KeyCombination
import javafx.scene.layout.Pane
import javafx.scene.layout.Region
import javafx.scene.shape.LineTo
import javafx.scene.shape.MoveTo
import javafx.scene.shape.Path
import javafx.scene.shape.Rectangle
import javafx.scene.transform.Scale
import javafx.scene.transform.Translate

/**
 * A surface for drawing diagrams: zooming, selecting, moving and resizing shapes, connecting them,
 * snapping edges together, stacking, grouping, and dropping things in from a palette.
 *
 * <p>It knows nothing about what the shapes mean. Overlapping or touching shapes is purely visual:
 * it never makes one shape belong to another.</p>
 *
 * <p>Every edit is one step in {@link #getUndoManager() undoManager}. To keep a model in step, do the
 * model's half in {@code onEdit} with the same undo manager, and it joins the same step:</p>
 *
 * <pre>{@code
 * surface.onEdit = { edit ->
 *     edit.removed.each { gone -> history.execute('Delete', { model.remove(gone.subject) }, { model.add(gone.subject) }) }
 * }
 * }</pre>
 */
@CompileStatic
class DiagramSurface extends Region {

    static final double MIN_ZOOM = 0.1d
    static final double MAX_ZOOM = 4d
    private static final double BAR = 12

    private final Pane viewport = new Pane()
    private final Path grid = new Path()
    private final Group world = new Group()
    private final Pane shapeLayer = new Pane()
    private final Group connectorLayer = new Group()
    private final Translate panning = new Translate()
    private final Scale scaling = new Scale()
    private final ScrollBar across = new ScrollBar()
    private final ScrollBar down = new ScrollBar(orientation: Orientation.VERTICAL)
    private boolean movingBars

    @PackageScope final DiagramOverlay overlay = new DiagramOverlay(this)
    @PackageScope final DiagramGestures gestures = new DiagramGestures(this)

    private final DoubleProperty zoom = new SimpleDoubleProperty(this, 'zoom', 1d)
    private final BooleanProperty showGrid = new SimpleBooleanProperty(this, 'showGrid', false)
    private final BooleanProperty snapToGrid = new SimpleBooleanProperty(this, 'snapToGrid', false)
    private final BooleanProperty snapToShapes = new SimpleBooleanProperty(this, 'snapToShapes', true)
    private final ObservableList<DiagramElement> selection = FXCollections.observableArrayList()
    private final ObservableList<DiagramElement> selectionView = FXCollections.unmodifiableObservableList(selection)

    double gridSize = 20
    UndoManager undoManager = new UndoManager()

    /** Called with a {@link DiagramEdit} when an edit is made, inside its undo step. Not called for undo and redo. */
    Closure onEdit

    /** Called with the shape or connector that was double-clicked. */
    Closure onOpen

    /** Decides whether a connector may join two shapes: {@code { source, target -> boolean }}. */
    Closure connectionRule = { DiagramShape from, DiagramShape to -> !from.is(to) }

    /** Called with a {@link DiagramDrop}. Return a shape to have it placed there, centred and selected. */
    Closure onDrop

    /** Which shape to highlight as the target of a drop: {@code { drop -> boolean }}. None by default. */
    Closure dropRule

    /** What can be dropped here. Items dragged from a {@code paletteView} by default. */
    List<DataFormat> dropFormats = [PaletteView.ITEM_FORMAT]

    final Action deleteAction = action('delete', 'Delete', 'delete', 'Delete') { deleteSelection() }
    final Action selectAllAction = action('selectAll', 'Select all', 'selectAll', 'Shortcut+A') { selectAll() }
    final Action toFrontAction = action('toFront', 'Bring to front', 'toFront', 'Shortcut+Shift+]') { bringToFront() }
    final Action toBackAction = action('toBack', 'Send to back', 'toBack', 'Shortcut+Shift+[') { sendToBack() }
    final Action groupAction = action('group', 'Group', 'group', 'Shortcut+G') { groupSelection() }
    final Action ungroupAction = action('ungroup', 'Ungroup', 'ungroup', 'Shortcut+Shift+G') { ungroupSelection() }
    final Action zoomInAction = action('zoomIn', 'Zoom in', 'zoomIn', 'Shortcut+=') { zoomBy(1.25d) }
    final Action zoomOutAction = action('zoomOut', 'Zoom out', 'zoomOut', 'Shortcut+Minus') { zoomBy(0.8d) }
    final Action zoomToFitAction = action('zoomToFit', 'Zoom to fit', 'zoomToFit', 'Shortcut+0') { zoomToFit() }

    DiagramSurface() {
        styleClass.add('diagram-surface')
        setFocusTraversable(true)
        setAccessibleRole(AccessibleRole.NODE)
        setAccessibleRoleDescription('diagram')
        viewport.styleClass.add('diagram-viewport')
        grid.styleClass.add('diagram-grid')
        grid.managed = false
        grid.mouseTransparent = true
        grid.visibleProperty().bind(showGrid)
        world.managed = false
        world.transforms.addAll(panning, scaling)
        world.children.addAll(shapeLayer, connectorLayer)
        viewport.children.addAll(grid, world, overlay)
        Rectangle clip = new Rectangle()
        clip.widthProperty().bind(viewport.widthProperty())
        clip.heightProperty().bind(viewport.heightProperty())
        viewport.clip = clip
        getChildren().addAll(viewport, across, down)

        scaling.xProperty().bind(zoom)
        scaling.yProperty().bind(zoom)
        InvalidationListener redraw = { requestLayout() } as InvalidationListener
        [zoom, panning.xProperty(), panning.yProperty(), showGrid].each { ((javafx.beans.Observable) it).addListener(redraw) }
        selection.addListener({ refreshActions(); requestLayout() } as ListChangeListener<DiagramElement>)
        across.valueProperty().addListener({ if (!movingBars) panning.x = -across.value } as InvalidationListener)
        down.valueProperty().addListener({ if (!movingBars) panning.y = -down.value } as InvalidationListener)
        gestures.install(viewport)
        refreshActions()
    }

    // ---- what is on the surface

    /** The shapes in stacking order, from the back to the front. */
    List<DiagramShape> getShapes() { shapeLayer.children.collect { Node n -> (DiagramShape) n } }

    List<DiagramConnector> getConnectors() { connectorLayer.children.collect { Node n -> (DiagramConnector) n } }

    /** The shape or connector with this id, or null. */
    DiagramElement find(String id) {
        ((DiagramElement) shapes.find { it.id == id }) ?: connectors.find { it.id == id }
    }

    /** Add shapes and connectors as one step that can be undone. */
    void add(DiagramElement... elements) {
        edit(elements.length == 1 ? 'Add' : 'Add ' + elements.length + ' items') { load(elements) }
    }

    /** Add shapes and connectors without an undo step, for filling the surface from a file or a model. */
    void load(DiagramElement... elements) { load(elements as List<DiagramElement>) }

    void load(Collection<? extends DiagramElement> elements) {
        elements.each { DiagramElement e ->
            if (e instanceof DiagramShape) shapeLayer.children.add((DiagramShape) e)
            else connectorLayer.children.add((DiagramConnector) e)
        }
        requestLayout()
    }

    /** Remove elements, along with the connectors attached to them, as one step that can be undone. */
    void remove(Collection<? extends DiagramElement> elements) {
        edit('Delete') {
            List<DiagramConnector> attached = connectors.findAll { elements.contains(it.source) || elements.contains(it.target) }
            shapeLayer.children.removeAll(elements.findAll { it instanceof DiagramShape } as Collection<Node>)
            connectorLayer.children.removeAll(attached)
            connectorLayer.children.removeAll(elements.findAll { it instanceof DiagramConnector } as Collection<Node>)
            dropMissingFromSelection()
        }
    }

    /** Remove everything and forget the undo history. */
    void clear() {
        selection.each { it.selected = false }
        selection.clear()
        shapeLayer.children.clear()
        connectorLayer.children.clear()
        undoManager.clear()
    }

    /**
     * Change shapes and connectors in any way and make one undo step of it. Edits inside the closure
     * join it, and if the closure fails everything goes back.
     */
    DiagramEdit edit(String description, Closure work) {
        if (editing) {
            work.call()
            return null
        }
        DiagramState before = DiagramState.of(this)
        editing = true
        try {
            work.call()
        } catch (Throwable t) {
            DiagramState.of(this).with { DiagramState now -> before.restore(this, now) }
            throw t
        } finally {
            editing = false
        }
        commit(description, before)
    }
    private boolean editing

    /** Record what has changed since {@code before} as one step. */
    @PackageScope
    DiagramEdit commit(String description, DiagramState before) {
        DiagramState after = DiagramState.of(this)
        DiagramEdit edit = before.changesTo(after, description)
        if (!edit.added && !edit.removed && !edit.changed && !edit.reordered) return null
        boolean first = true   // the edit has already happened
        undoManager.group(description) {
            undoManager.execute(description,
                    { if (!first) { after.restore(this, before); changedOutside() }; first = false },
                    { before.restore(this, after); changedOutside() })
            onEdit?.call(edit)
        }
        refreshActions()
        requestLayout()
        revision.set(revision.get() + 1)
        edit
    }

    private final ReadOnlyIntegerWrapper revision = new ReadOnlyIntegerWrapper(this, 'revision')

    /** Goes up after every edit, undo and redo. Listen to it to keep something beside the diagram up to date. */
    ReadOnlyIntegerProperty revisionProperty() { revision.readOnlyProperty }
    int getRevision() { revision.get() }

    private void changedOutside() {
        dropMissingFromSelection()
        refreshActions()
        requestLayout()
        revision.set(revision.get() + 1)
    }

    private void dropMissingFromSelection() {
        List<DiagramElement> gone = selection.findAll { ((Node) it).parent == null }
        gone.each { it.selected = false }
        if (gone) selection.removeAll(gone)
    }

    @PackageScope void arrangeShapes(List<DiagramShape> order) { shapeLayer.children.setAll(order) }
    @PackageScope void arrangeConnectors(List<DiagramConnector> order) { connectorLayer.children.setAll(order) }

    // ---- finding things

    /** The top shape a click at this point would pick up. Clicks go straight through the inside of a frame. */
    DiagramShape shapeAt(double x, double y) { shapes.reverse().find { it.hits(x, y, slack) } }

    /** The top shape a connector can be attached to at this point, looking through frames in the same way. */
    DiagramShape connectableAt(double x, double y) {
        shapes.reverse().find { it.connectable && it.hits(x, y, slack) }
    }

    DiagramConnector connectorAt(double x, double y) { connectors.reverse().find { it.hits(x, y, slack) } }

    /** The frames around this point, from the back of the stacking order to the front. */
    List<DiagramFrame> framesAt(double x, double y) {
        shapes.findAll { it instanceof DiagramFrame && ((DiagramFrame) it).surrounds(x, y) } as List<DiagramFrame>
    }

    /** A few pixels on screen, in diagram units. */
    @PackageScope double getSlack() { 4 / getZoom() }

    // ---- selection

    ObservableList<DiagramElement> getSelection() { selectionView }

    /** Select exactly these. */
    void select(DiagramElement... elements) { select(elements as List<DiagramElement>) }

    void select(Collection<? extends DiagramElement> elements) {
        selection.each { it.selected = false }
        elements.each { it.selected = true }
        selection.setAll(elements.unique(false) { DiagramElement a, DiagramElement b -> a.is(b) ? 0 : 1 })
    }

    void selectAll() { select((shapes as List<DiagramElement>) + (connectors as List<DiagramElement>)) }
    void clearSelection() { select([] as List<DiagramElement>) }

    List<DiagramShape> getSelectedShapes() {
        Set<DiagramElement> chosen = selection.toSet()
        shapes.findAll { chosen.contains(it) }
    }

    /** The element itself, or every shape in its group. */
    @PackageScope
    List<DiagramElement> withGroup(DiagramElement e) {
        String group = e instanceof DiagramShape ? ((DiagramShape) e).groupId : null
        group == null ? [e] : shapes.findAll { it.groupId == group } as List<DiagramElement>
    }

    void deleteSelection() { remove(new ArrayList<DiagramElement>(selection)) }

    // ---- stacking and grouping

    void bringToFront() {
        List<DiagramShape> chosen = selectedShapes
        edit('Bring to front') { arrangeShapes((shapes - chosen) + chosen) }
    }

    void sendToBack() {
        List<DiagramShape> chosen = selectedShapes
        edit('Send to back') { arrangeShapes(chosen + (shapes - chosen)) }
    }

    /** Make the selected shapes move and be selected together. This is only about the drawing. */
    void groupSelection() {
        List<DiagramShape> chosen = selectedShapes
        if (chosen.size() < 2) return
        String id = UUID.randomUUID().toString()
        edit('Group') { chosen.each { it.groupId = id } }
    }

    void ungroupSelection() {
        List<DiagramShape> chosen = selectedShapes
        edit('Ungroup') { chosen.each { it.groupId = null } }
    }

    /** Colour the inside of the selected shapes, or give them back the stylesheet's colour with null. */
    void fillSelection(Color colour) {
        List<DiagramShape> chosen = selectedShapes
        edit('Fill colour') { chosen.each { it.fill = colour } }
    }

    /** Colour the selected connectors and the outlines of the selected shapes. Null is the stylesheet's colour. */
    void strokeSelection(Color colour) {
        edit('Line colour') { selection.each { it.stroke = colour } }
    }

    /**
     * Change the look of everything selected as one undo step: {@code surface.changeLook('Bold', bold: true)}.
     * Null for a property leaves it to the stylesheet.
     */
    void changeLook(Map<String, ?> values, String label) {
        edit(label) { selection.each { DiagramElement e -> e.look = e.look.change(values) } }
    }

    /** Change the application's own settings of the selected shapes, or of those given. Null takes one away. */
    void changeOptions(Map<String, ?> values, String label, Collection<? extends DiagramShape> of = selectedShapes) {
        List<DiagramShape> chosen = new ArrayList<DiagramShape>(of)
        edit(label) { chosen.each { DiagramShape s -> s.options = (s.options + values) as Map<String, Object> } }
    }

    // ---- tools

    /**
     * Have the next drag from one shape to another make a connector. Letting go anywhere else makes
     * nothing. {@code factory} is {@code { source, target -> connector }}; a plain line if left out.
     * Escape puts the tool down, and so does using it unless it is {@code sticky}.
     */
    void armConnect(Closure factory = null, boolean sticky = false) { gestures.armConnect(factory, sticky) }

    /**
     * Have the next click place something, by calling {@code onDrop} with this as its data. Dragging
     * instead draws it to size.
     */
    void armPlace(Object data, boolean sticky = false) { gestures.armPlace(data, sticky) }

    void disarm() { gestures.disarm() }

    /** The pointer over the diagram while a tool is in hand. */
    Cursor getToolCursor() { gestures.toolCursor }
    void setToolCursor(Cursor cursor) { gestures.toolCursor = cursor ?: Cursor.CROSSHAIR }
    /** Whether a tool is in hand. Turns false when it is used or put down. */
    ReadOnlyBooleanProperty armedProperty() { gestures.armed.readOnlyProperty }
    boolean isArmed() { gestures.armed.get() }

    /** Drop something at a point of the diagram, as if the user had. */
    void dropAt(Object data, double x, double y, DataFormat format = null) { dropAt(data, x, y, format, null) }

    /** @param drawn the box to make it fit, or null for its own size */
    @PackageScope
    void dropAt(Object data, double x, double y, DataFormat format, Bounds drawn) {
        DiagramDrop drop = dropFor(data, x, y, format)
        Object placed = onDrop?.call(drop)
        if (placed instanceof DiagramShape) {
            DiagramShape shape = (DiagramShape) placed
            edit('Add') {
                if (shape.parent == null) load(shape)
                shape.applyCss()
                shape.autosize()
                if (drawn != null && shape.sizable) {
                    shape.geometry = new ShapeGeometry(drawn.minX, drawn.minY,
                            Math.max(shape.minWidth(-1), drawn.width), Math.max(shape.minHeight(-1), drawn.height))
                } else {
                    shape.relocate(Math.round(x - shape.width / 2), Math.round(y - shape.height / 2))
                }
            }
            select(shape)
        }
    }

    @PackageScope
    DiagramDrop dropFor(Object data, double x, double y, DataFormat format) {
        new DiagramDrop(data: data, format: format, x: x, y: y, target: shapeAt(x, y), frames: framesAt(x, y))
    }

    @PackageScope
    boolean mayConnect(DiagramShape from, DiagramShape to) {
        from != null && to != null && (connectionRule == null || connectionRule.call(from, to) as boolean)
    }

    // ---- zoom and pan

    DoubleProperty zoomProperty() { zoom }
    double getZoom() { zoom.get() }

    /** Zoom, keeping the middle of the view where it is. */
    void setZoom(double value) { zoomAt(value, viewport.width / 2, viewport.height / 2) }

    void zoomBy(double factor) { setZoom(getZoom() * factor) }

    /** Zoom, keeping the point at these view coordinates where it is. */
    void zoomAt(double value, double viewX, double viewY) {
        Point2D fixed = toDiagram(viewX, viewY)
        zoom.set(Math.max(MIN_ZOOM, Math.min(MAX_ZOOM, value)))
        panning.x = viewX - fixed.x * getZoom()
        panning.y = viewY - fixed.y * getZoom()
    }

    void panBy(double dx, double dy) {
        panning.x += dx
        panning.y += dy
    }

    /** Show the whole diagram, without enlarging it. */
    void zoomToFit() {
        layout()
        Bounds all = contentBounds
        if (all == null || viewport.width <= 0 || viewport.height <= 0) return
        double margin = 24
        zoom.set(Math.max(MIN_ZOOM, Math.min(1d, Math.min((viewport.width - 2 * margin) / Math.max(1d, all.width),
                (viewport.height - 2 * margin) / Math.max(1d, all.height)))))
        panning.x = viewport.width / 2 - all.centerX * getZoom()
        panning.y = viewport.height / 2 - all.centerY * getZoom()
    }

    Point2D toDiagram(double viewX, double viewY) {
        new Point2D((viewX - panning.x) / getZoom(), (viewY - panning.y) / getZoom())
    }

    Point2D toView(double x, double y) { new Point2D(x * getZoom() + panning.x, y * getZoom() + panning.y) }

    /** The part of the diagram that can be seen. */
    Bounds getVisibleArea() {
        Point2D corner = toDiagram(0, 0)
        new BoundingBox(corner.x, corner.y, viewport.width / getZoom(), viewport.height / getZoom())
    }

    /** The space everything takes up, or null if the surface is empty. */
    Bounds getContentBounds() {
        List<Bounds> boxes = shapes.collect { DiagramShape s -> s.box }
        connectors.each { DiagramConnector c ->
            c.points.each { Point2D p -> boxes << new BoundingBox(p.x, p.y, 0, 0) }
            c.labels.each { ConnectorLabel l -> boxes << l.boundsInParent }
        }
        Snapper.union(boxes)
    }

    BooleanProperty showGridProperty() { showGrid }
    boolean isShowGrid() { showGrid.get() }
    void setShowGrid(boolean show) { showGrid.set(show) }

    /** Line shapes up with the grid. Lining up with another shape comes first. */
    BooleanProperty snapToGridProperty() { snapToGrid }
    boolean isSnapToGrid() { snapToGrid.get() }
    void setSnapToGrid(boolean snap) { snapToGrid.set(snap) }

    /** Line edges and centres up with other shapes while dragging. Holding Alt turns it off for a moment. */
    BooleanProperty snapToShapesProperty() { snapToShapes }
    boolean isSnapToShapes() { snapToShapes.get() }
    void setSnapToShapes(boolean snap) { snapToShapes.set(snap) }

    // ---- saving the layout

    /**
     * Where everything is, as plain maps, lists and numbers that can be written as JSON. Elements are
     * known by their ids, so give them ids first. Each diagram has its own layout.
     */
    Map<String, Object> saveLayout() {
        List<Map<String, Object>> shapeList = shapes.collect { DiagramShape s ->
            ShapeGeometry g = s.geometry
            Map<String, Object> saved = ([id: s.id, x: g.x(), y: g.y(), width: g.width(), height: g.height(), group: s.groupId,
              fill: s.fill?.toString(), stroke: s.stroke?.toString()] as Map<String, Object>)
            if (!s.look.default) saved.look = s.look.toMap()
            if (s.options) saved.options = new LinkedHashMap<String, Object>(s.options)
            saved
        }
        List<Map<String, Object>> connectorList = connectors.collect { DiagramConnector c ->
            Map<String, Object> saved = ([id: c.id, source: c.source?.id, target: c.target?.id,
              sourceAnchor: pair(c.sourceAnchor), targetAnchor: pair(c.targetAnchor),
              bends: c.bends.collect { pair(it) }, labels: c.labels.collect { pair(it.offset) },
              stroke: c.stroke?.toString()] as Map<String, Object>)
            if (!c.look.default) saved.look = c.look.toMap()
            saved
        }
        ([shapes: shapeList, connectors: connectorList] as Map<String, Object>)
    }

    /** Put everything back where a saved layout has it. Elements the layout doesn't mention stay put, in front. */
    void restoreLayout(Map<String, Object> layout) {
        Map<String, DiagramShape> byId = shapes.findAll { it.id != null }.collectEntries { [it.id, it] } as Map<String, DiagramShape>
        List<DiagramShape> order = []
        ((List<Map<String, Object>>) layout.shapes).each { Map<String, Object> m ->
            DiagramShape s = byId[(String) m.id]
            if (s == null) return
            order << s
            s.geometry = new ShapeGeometry(m.x as double, m.y as double, m.width as double, m.height as double)
            s.groupId = (String) m.group
            s.fill = DiagramColors.parse(m.fill)
            s.stroke = DiagramColors.parse(m.stroke)
            s.look = look(m.look)
            s.options = (Map<String, Object>) m.options
        }
        arrangeShapes(order + (shapes - order))
        Map<String, DiagramConnector> lines = connectors.findAll { it.id != null }.collectEntries { [it.id, it] } as Map<String, DiagramConnector>
        ((List<Map<String, Object>>) layout.connectors).each { Map<String, Object> m ->
            DiagramConnector c = lines[(String) m.id]
            if (c == null) return
            if (byId[(String) m.source] != null) c.source = byId[(String) m.source]
            if (byId[(String) m.target] != null) c.target = byId[(String) m.target]
            c.sourceAnchor = point(m.sourceAnchor)
            c.targetAnchor = point(m.targetAnchor)
            c.stroke = DiagramColors.parse(m.stroke)
            c.look = look(m.look)
            c.bends = ((List) m.bends).collect { point(it) }
            List offsets = (List) m.labels
            c.labels.eachWithIndex { ConnectorLabel l, int i -> if (i < offsets.size()) l.offset = point(offsets[i]) }
            c.placeLabels()
        }
        requestLayout()
    }

    /** What a newer version may have added is left out rather than refused. */
    private static DiagramLook look(Object saved) {
        Map<String, Object> m = (Map<String, Object>) saved
        m ? new DiagramLook(m.subMap(DiagramLook.NAMES).findAll { it.value != null } as Map<String, Object>) : DiagramLook.DEFAULT
    }

    private static List<Double> pair(Point2D p) { p == null ? null : [p.x, p.y] }

    private static Point2D point(Object pair) {
        List<Number> xy = (List<Number>) pair
        xy == null ? null : new Point2D(xy[0].doubleValue(), xy[1].doubleValue())
    }

    // ---- drawing

    @Override
    protected void layoutChildren() {
        double w = getWidth(), h = getHeight()
        viewport.resizeRelocate(0, 0, w, h)
        viewport.layout()   // sizes the shapes, so that the handles and scroll bars fit them
        drawGrid(w, h)
        overlay.refresh()
        placeBars(w, h)
    }

    private void drawGrid(double w, double h) {
        if (!isShowGrid()) return
        double step = gridSize * getZoom()
        while (step < 8) step *= 2
        double x0 = panning.x % step, y0 = panning.y % step
        List<javafx.scene.shape.PathElement> lines = []
        for (double x = x0 - step; x < w + step; x += step) lines.addAll(new MoveTo(x, 0), new LineTo(x, h))
        for (double y = y0 - step; y < h + step; y += step) lines.addAll(new MoveTo(0, y), new LineTo(w, y))
        grid.elements.setAll(lines)
    }

    private void placeBars(double w, double h) {
        Bounds all = contentBounds, seen = visibleArea
        boolean wide = all != null && (all.minX < seen.minX || all.maxX > seen.maxX)
        boolean tall = all != null && (all.minY < seen.minY || all.maxY > seen.maxY)
        across.visible = wide
        down.visible = tall
        movingBars = true
        try {
            if (wide) {
                across.resizeRelocate(0, h - BAR, w - (tall ? BAR : 0), BAR)
                setBar(across, all.minX, all.maxX, seen.minX, seen.width)
            }
            if (tall) {
                down.resizeRelocate(w - BAR, 0, BAR, h - (wide ? BAR : 0))
                setBar(down, all.minY, all.maxY, seen.minY, seen.height)
            }
        } finally {
            movingBars = false
        }
    }

    private void setBar(ScrollBar bar, double from, double to, double at, double length) {
        double z = getZoom(), room = 24 / z
        double first = Math.min(from - room, at) * z, last = Math.max(to + room, at + length) * z
        bar.min = first
        bar.max = Math.max(first + 1, last - length * z)
        bar.visibleAmount = (bar.max - bar.min) * Math.min(1d, length * z / (last - first))
        bar.unitIncrement = 20
        bar.blockIncrement = length * z * 0.9d
        bar.value = at * z
    }

    @Override protected double computePrefWidth(double height) { 600 }
    @Override protected double computePrefHeight(double width) { 400 }
    @Override protected double computeMinWidth(double height) { 50 }
    @Override protected double computeMinHeight(double width) { 50 }

    @Override
    String getUserAgentStylesheet() { DiagramSurface.getResource('diagram.css').toExternalForm() }

    // ---- actions

    /** Everything above that has a keyboard shortcut. The surface answers to them while it has the focus. */
    List<Action> getActions() {
        [deleteAction, selectAllAction, toFrontAction, toBackAction, groupAction, ungroupAction,
         zoomInAction, zoomOutAction, zoomToFitAction, undoManager.undoAction, undoManager.redoAction]
    }

    private void refreshActions() {
        List<DiagramShape> chosen = selectedShapes
        deleteAction.enabled = !selection.isEmpty()
        toFrontAction.enabled = toBackAction.enabled = !chosen.isEmpty()
        groupAction.enabled = chosen.size() > 1
        ungroupAction.enabled = chosen.any { it.groupId != null }
    }

    private static Action action(String id, String name, String icon, String keys, Closure work) {
        Action action = new Action()
        action.id = id
        action.name = name
        action.icon = icon
        action.accelerator = KeyCombination.valueOf(keys)
        action.onAction = { work.call() }
        action
    }
}
