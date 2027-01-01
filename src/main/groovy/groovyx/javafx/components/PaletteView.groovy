/*
 * SPDX-License-Identifier: Apache-2.0
 *
 * Copyright 2011-2024 the original author or authors.
 */
package groovyx.javafx.components

import groovyx.javafx.appsupport.Action
import groovyx.javafx.components.palette.PaletteGroup
import groovyx.javafx.components.palette.PaletteItem
import groovyx.javafx.components.palette.PaletteModel
import javafx.beans.property.ObjectProperty
import javafx.beans.property.SimpleObjectProperty
import javafx.beans.value.ChangeListener
import javafx.beans.value.ObservableValue
import javafx.css.PseudoClass
import javafx.geometry.Pos
import javafx.scene.Cursor
import javafx.scene.ImageCursor
import javafx.scene.Group
import javafx.scene.Node
import javafx.scene.SnapshotParameters
import javafx.scene.control.*
import javafx.scene.image.Image
import javafx.scene.image.ImageView
import javafx.scene.effect.DropShadow
import javafx.scene.input.ClipboardContent
import javafx.scene.input.DataFormat
import javafx.scene.input.DragEvent
import javafx.scene.input.MouseEvent
import javafx.scene.input.TransferMode
import javafx.scene.layout.BorderPane
import javafx.scene.layout.HBox
import javafx.scene.layout.Priority
import javafx.scene.layout.VBox
import javafx.scene.paint.Color
import javafx.scene.shape.Line

/**
 * Generic palette container supporting two rendering strategies:
 *
 * TREE_VIEW (default):
 *   - Left rail (Create/Explore mode toggle)
 *   - Top mini toolbar (expand/collapse all)
 *   - Center: grouped tool list in a TreeView
 *
 * TITLED_PANE:
 *   - VBox of collapsible TitledPane groups
 *   - Each item rendered as a full-width Button
 *
 * App provides a PaletteModel and listens to onItemSelected / onItemActivated.
 *
 * Items can also be dragged out. The dragboard then holds the item's id under ITEM_FORMAT.
 * An item with items of its own opens to show those related tools.
 *
 * With selectTools on, it is a toolbox: a click picks a tool, which stays highlighted as the selectedTool
 * until it is clicked again, another is picked, or the app sets selectedTool to null.
 */
class PaletteView extends BorderPane {

    /** What a dragged item's id is stored under. */
    static final DataFormat ITEM_FORMAT = new DataFormat('application/x-groovyfx-palette-item')

    private static final PseudoClass SELECTED = PseudoClass.getPseudoClass('selected')
    /** On a closed group, or an item whose related tools are closed, when the selected tool is inside. */
    private static final PseudoClass HOLDS_SELECTED = PseudoClass.getPseudoClass('holds-selected')

    enum Mode { CREATE, EXPLORE }

    /**
     * Rendering strategy for the palette content.
     * TREE_VIEW: TreeView with mode rail (default).
     * TITLED_PANE: VBox of collapsible TitledPanes with button items.
     */
    enum RenderStrategy { TREE_VIEW, TITLED_PANE }

    final ObjectProperty<Mode> modeProperty = new SimpleObjectProperty<>(Mode.CREATE)
    final ObjectProperty<PaletteModel> modelProperty = new SimpleObjectProperty<>(null)

    /** The tool in hand, or null. Only a click with selectTools on, or the app, changes it. */
    final ObjectProperty<PaletteItem> selectedToolProperty = new SimpleObjectProperty<>(this, 'selectedTool', null)

    /** Whether a click picks a tool and keeps it highlighted, rather than being like pressing a button. */
    boolean selectTools = false

    /**
     * Actions to show as small buttons along the top, such as zoom in and zoom out. With selectTools on,
     * an arrow comes before them: the plain pointer, highlighted while no tool is in hand.
     */
    private List<Action> stripActions
    private ToggleButton arrowButton

    /** Rendering strategy — can be changed at any time; the view is rebuilt. */
    RenderStrategy renderStrategy = RenderStrategy.TREE_VIEW

    /** Fires on single selection of a leaf item (TREE_VIEW strategy). */
    Closure onItemSelected

    /** Fires on activation of a leaf item (double-click, Enter, or button click). */
    Closure onItemActivated

    // ---- TREE_VIEW UI parts
    private final ToggleButton createBtn = new ToggleButton("Create")
    private final ToggleButton exploreBtn = new ToggleButton("Explore")
    private ToolBar treeBar
    private final TreeView<Object> tree = new TreeView<>()
    private final TreeItem<Object> root = new TreeItem<>("ROOT")

    // ---- TITLED_PANE UI parts
    private final VBox titledPaneContainer = new VBox(6)
    private final Map<PaletteItem, Button> itemButtons = new IdentityHashMap<>()
    private final List<Closure> closedMarkers = []

    PaletteView() {
        buildUI()
        wire()
    }

    void setModel(PaletteModel model) { modelProperty.set(model) }
    PaletteModel getModel() { modelProperty.get() }

    ObjectProperty<PaletteItem> selectedToolProperty() { selectedToolProperty }
    PaletteItem getSelectedTool() { selectedToolProperty.get() }
    void setSelectedTool(PaletteItem item) { selectedToolProperty.set(item) }

    List<Action> getStripActions() { stripActions }
    void setStripActions(List<Action> actions) {
        stripActions = actions
        showTop()
    }

    void setSelectTools(boolean select) {
        selectTools = select
        showTop()
    }

    private void showTop() {
        arrowButton = null
        def rows = []
        if (stripActions != null) rows << buildStrip()
        if (renderStrategy == RenderStrategy.TREE_VIEW) rows << treeBar
        setTop(rows.size() > 1 ? new VBox(*rows) : rows ? rows[0] : null)
    }

    private ToolBar buildStrip() {
        def strip = new ToolBar()
        strip.styleClass.add('palette-strip')
        if (selectTools) {
            arrowButton = new ToggleButton(null, new Icon(iconName: 'pointer', size: 16))
            arrowButton.styleClass.add('palette-item')
            arrowButton.accessibleText = 'Select'
            arrowButton.tooltip = new Tooltip('Select')
            arrowButton.selected = getSelectedTool() == null
            arrowButton.setOnAction {
                setSelectedTool(null)
                arrowButton.selected = true     // it isn't put down by clicking it again
            }
            strip.items.add(arrowButton)
        }
        stripActions.each { Action action ->
            def b = new IconButton(action: action, iconSize: 16d)
            b.contentDisplay = ContentDisplay.GRAPHIC_ONLY
            b.styleClass.add('palette-item')
            b.accessibleText = action.name
            b.tooltip = new Tooltip(action.name)
            strip.items.add(b)
        }
        strip
    }

    /** A pointer to draw with: a cross with the tool's icon beside it. */
    static Cursor cursorFor(PaletteItem item) {
        if (!item?.icon || !Icon.isBuiltIn(item.icon)) return Cursor.CROSSHAIR
        def ink = Color.web('#1f2328')
        def icon = new Icon(iconName: item.icon, size: 15, fill: ink)
        icon.relocate(16, 16)
        def cross = [new Line(1.5, 9.5, 17.5, 9.5), new Line(9.5, 1.5, 9.5, 17.5)]
        cross*.stroke = ink
        def drawing = new Group(*cross, icon)
        drawing.effect = new DropShadow(javafx.scene.effect.BlurType.ONE_PASS_BOX, Color.WHITE, 3, 0.95, 0, 0)   // seen on a dark diagram too
        def image = new Group(drawing).snapshot(new SnapshotParameters(fill: Color.TRANSPARENT,
                viewport: new javafx.geometry.Rectangle2D(0, 0, 32, 32)), null)
        new ImageCursor(image, 9, 9)
    }

    void setRenderStrategy(RenderStrategy strategy) {
        if (strategy == null || strategy == renderStrategy) return
        renderStrategy = strategy
        setLeft(null)
        buildUI()
        showTop()
        rebuildContent(getModel())
    }

    Mode getMode() { modeProperty.get() }
    void setMode(Mode m) { modeProperty.set(m) }

    // -------------------------------------------------------------------------
    // UI construction
    // -------------------------------------------------------------------------

    private void buildUI() {
        if (renderStrategy == RenderStrategy.TITLED_PANE) {
            buildTitledPaneUI()
        } else {
            buildTreeViewUI()
        }
    }

    private void buildTreeViewUI() {
        // ---- top mini toolbar
        def expandAllBtn = new Button("+")
        expandAllBtn.tooltip = new Tooltip("Expand all")
        def collapseAllBtn = new Button("-")
        collapseAllBtn.tooltip = new Tooltip("Collapse all")
        treeBar = new ToolBar(expandAllBtn, collapseAllBtn)
        showTop()

        // ---- left rail
        def tg = new ToggleGroup()
        createBtn.toggleGroup = tg
        exploreBtn.toggleGroup = tg
        createBtn.selected = true
        createBtn.maxWidth = Double.MAX_VALUE
        exploreBtn.maxWidth = Double.MAX_VALUE
        def rail = new VBox(createBtn, exploreBtn)
        rail.styleClass.add("palette-rail")
        setLeft(rail)

        // ---- center tree
        tree.root = root
        tree.showRoot = false
        setCenter(tree)

        expandAllBtn.setOnAction { expandAll(root, true) }
        collapseAllBtn.setOnAction { expandAll(root, false) }
    }

    private void buildTitledPaneUI() {
        titledPaneContainer.styleClass.add("palette-view")
        setCenter(new ScrollPane(titledPaneContainer).tap {
            fitToWidth = true
            styleClass.add("palette-scroll")
        })
    }

    // -------------------------------------------------------------------------
    // Wiring
    // -------------------------------------------------------------------------

    private void wire() {
        createBtn.setOnAction { modeProperty.set(Mode.CREATE) }
        exploreBtn.setOnAction { modeProperty.set(Mode.EXPLORE) }

        modelProperty.addListener({ ObservableValue obs, oldV, newV ->
            rebuildContent(newV)
        } as ChangeListener<PaletteModel>)

        selectedToolProperty.addListener({ ObservableValue obs, oldV, newV -> showSelectedTool() } as ChangeListener<PaletteItem>)

        if (renderStrategy == RenderStrategy.TREE_VIEW) {
            tree.selectionModel.selectedItemProperty().addListener({ ObservableValue obs, oldV, newV ->
                def v = newV?.value
                if (selectTools) setSelectedTool(v instanceof PaletteItem ? (PaletteItem) v : null)
                if (v instanceof PaletteItem) onItemSelected?.call(v)
            } as ChangeListener<TreeItem>)

            tree.setOnMouseClicked { evt ->
                if (evt.clickCount < 2) return
                def item = tree.selectionModel.selectedItem
                if (item?.value instanceof PaletteItem) onItemActivated?.call(item.value)
                evt.consume()
            }

            tree.setOnKeyPressed { evt ->
                if (evt.code?.name() != "ENTER") return
                def item = tree.selectionModel.selectedItem
                if (item?.value instanceof PaletteItem) onItemActivated?.call(item.value)
                evt.consume()
            }
        }
    }

    private void rebuildContent(PaletteModel model) {
        setSelectedTool(null)
        itemButtons.clear()
        closedMarkers.clear()
        if (renderStrategy == RenderStrategy.TITLED_PANE) {
            rebuildTitledPanes(model)
        } else {
            rebuildTree(model)
        }
    }

    // -------------------------------------------------------------------------
    // TreeView rebuild
    // -------------------------------------------------------------------------

    private void rebuildTree(PaletteModel model) {
        root.children.clear()
        if (model == null) return

        model.groups?.each { PaletteGroup g ->
            def gItem = new TreeItem<Object>(g)
            gItem.expanded = true
            g.items?.each { PaletteItem it ->
                gItem.children.add(treeItem(it))
            }
            root.children.add(gItem)
        }

        tree.setCellFactory { tv ->
            def cell = new TreeCell<Object>() {
                @Override
                protected void updateItem(Object item, boolean empty) {
                    super.updateItem(item, empty)
                    if (empty || item == null) { text = null; graphic = null; disable = false; return }
                    if (item instanceof PaletteGroup) {
                        text = ((PaletteGroup) item).label; disable = false
                    } else if (item instanceof PaletteItem) {
                        def pi = (PaletteItem) item
                        text = pi.label; disable = !pi.enabled
                    } else {
                        text = item.toString(); disable = false
                    }
                    graphic = item instanceof PaletteItem ? iconFor((PaletteItem) item) : null
                }
            }
            dragOut(cell) { cell.item instanceof PaletteItem ? (PaletteItem) cell.item : null }
            cell
        }
    }

    private static TreeItem<Object> treeItem(PaletteItem item) {
        def node = new TreeItem<Object>(item)
        item.items?.each { node.children.add(treeItem(it)) }
        node
    }

    // -------------------------------------------------------------------------
    // TitledPane rebuild (TITLED_PANE strategy)
    // -------------------------------------------------------------------------

    private void rebuildTitledPanes(PaletteModel model) {
        titledPaneContainer.children.clear()
        if (!model) return
        model.groups?.each { PaletteGroup group ->
            titledPaneContainer.children.add(buildGroup(group))
        }
    }

    /**
     * Builds a collapsible TitledPane for a PaletteGroup.
     * Used by the TITLED_PANE rendering strategy.
     */
    protected TitledPane buildGroup(PaletteGroup group) {
        def content = new VBox(2)
        content.styleClass.add("palette-group-content")
        group.items?.each { PaletteItem item ->
            content.children.add(item.items ? buildRelatedTools(item) : buildItemButton(item))
        }
        def tp = new TitledPane(group.label, content)
        tp.expanded = group.expanded
        tp.collapsible = group.collapsible
        tp.styleClass.add("palette-group")
        markWhenClosed(tp, tp.expandedProperty(), group.items)
        return tp
    }

    /**
     * Builds a full-width Button for a PaletteItem.
     * Used by the TITLED_PANE rendering strategy.
     */
    protected Button buildItemButton(PaletteItem item) {
        def b = new Button(item.label)
        b.alignment = Pos.CENTER_LEFT
        if (item.tooltip) b.tooltip = new Tooltip(item.tooltip)
        b.disable = !item.enabled
        b.maxWidth = Double.MAX_VALUE
        b.styleClass.add("palette-item")
        b.graphic = iconFor(item)
        dragOut(b) { item }
        b.setOnAction { activate(item) }
        // A click whose hand slips far enough to start a drag, but that ends where it began, is still a click
        b.addEventHandler(DragEvent.DRAG_OVER) { DragEvent e ->
            if (!b.is(e.gestureSource)) return
            e.acceptTransferModes(TransferMode.COPY)
            e.consume()
        }
        b.addEventHandler(DragEvent.DRAG_DROPPED) { DragEvent e ->
            if (!b.is(e.gestureSource)) return
            e.dropCompleted = true
            e.consume()
            activate(item)
        }
        itemButtons[item] = b
        b.pseudoClassStateChanged(SELECTED, item.is(getSelectedTool()))
        return b
    }

    private void activate(PaletteItem item) {
        if (selectTools) {
            boolean putDown = item.is(getSelectedTool())
            setSelectedTool(putDown ? null : item)
            if (putDown) return
        }
        onItemActivated?.call(item)
    }

    private void showSelectedTool() {
        PaletteItem tool = getSelectedTool()
        arrowButton?.selected = tool == null
        itemButtons.each { item, button -> button.pseudoClassStateChanged(SELECTED, item.is(tool)) }
        closedMarkers*.call()
        if (renderStrategy != RenderStrategy.TREE_VIEW || tree.selectionModel.selectedItem?.value.is(tool)) return
        def node = tool ? nodeOf(root, tool) : null
        if (node) tree.selectionModel.select(node) else tree.selectionModel.clearSelection()
    }

    private void markWhenClosed(Node node, ObservableValue<Boolean> open, List<PaletteItem> inside) {
        def mark = { node.pseudoClassStateChanged(HOLDS_SELECTED, !open.value && holds(inside, getSelectedTool())) }
        open.addListener({ ObservableValue obs, oldV, newV -> mark() } as ChangeListener<Boolean>)
        closedMarkers << mark
        mark()
    }

    private static boolean holds(List<PaletteItem> items, PaletteItem tool) {
        tool != null && items.any { it.is(tool) || holds(it.items, tool) }
    }

    private static TreeItem<Object> nodeOf(TreeItem<Object> from, PaletteItem item) {
        if (from.value.is(item)) return from
        for (child in from.children) {
            def found = nodeOf(child, item)
            if (found) return found
        }
        null
    }

    /** The item's own button, with an arrow beside it that opens the related tools underneath. */
    protected Node buildRelatedTools(PaletteItem item) {
        def related = new VBox(2)
        related.styleClass.add("palette-related")
        item.items.each { PaletteItem it -> related.children.add(it.items ? buildRelatedTools(it) : buildItemButton(it)) }
        related.managedProperty().bind(related.visibleProperty())

        def main = buildItemButton(item)
        HBox.setHgrow(main, Priority.ALWAYS)
        def arrow = new ToggleButton(null, new Icon(iconName: 'expand', size: 12))
        arrow.accessibleText = "More like ${item.label}".toString()
        arrow.styleClass.add("palette-expand")
        arrow.disable = !item.enabled
        arrow.maxHeight = Double.MAX_VALUE
        related.visibleProperty().bind(arrow.selectedProperty())
        markWhenClosed(main, arrow.selectedProperty(), item.items)
        return new VBox(new HBox(main, arrow), related)
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    /** A built-in icon by name, or an image on the classpath. */
    private Node iconFor(PaletteItem item) {
        if (!item.icon) return null
        if (Icon.isBuiltIn(item.icon)) return new Icon(iconName: item.icon, size: 16)
        def url = getClass().getResource(item.icon)
        if (!url) return null
        def iv = new ImageView(new Image(url.toExternalForm()))
        iv.styleClass.add("palette-item-icon")
        return iv
    }

    private static void dragOut(Node source, Closure<PaletteItem> itemOf) {
        source.addEventHandler(MouseEvent.DRAG_DETECTED) { MouseEvent e ->
            PaletteItem item = itemOf()
            if (!item?.id || !item.enabled) return
            def board = source.startDragAndDrop(TransferMode.COPY)
            def content = new ClipboardContent()
            content.put(ITEM_FORMAT, item.id)
            board.setContent(content)
            board.dragView = source.snapshot(null, null)
            e.consume()
        }
    }

    private static void expandAll(TreeItem<?> item, boolean expanded) {
        if (item == null) return
        item.expanded = expanded
        item.children?.each { expandAll(it, expanded) }
    }
}
