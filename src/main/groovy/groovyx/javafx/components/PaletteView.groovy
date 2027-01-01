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
import javafx.beans.property.BooleanProperty
import javafx.beans.property.ObjectProperty
import javafx.beans.property.SimpleBooleanProperty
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
import javafx.scene.input.KeyCode
import javafx.scene.input.KeyEvent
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
 *   - Opening a group closes the others, unless they are pinned or concertina is off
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

    private static final PseudoClass EXPANDED = PseudoClass.getPseudoClass('expanded')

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
     * Whether opening a group closes the others, and opening an item's related tools closes those of the
     * items beside it, apart from pinned ones (TITLED_PANE strategy).
     * The user can change it by right-clicking a header.
     */
    private final BooleanProperty concertinaProperty = new SimpleBooleanProperty(this, 'concertina', true)

    /**
     * Tools for the strip along the top, after the actions. One with items of its own gets a drop-down
     * of itself and those, and remembers which was picked last.
     */
    private List<PaletteItem> stripTools
    private final List<Closure> stripMarkers = []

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
    private final List<Closure> defaultMarkers = []
    private final Map<PaletteItem, ToggleButton> expandArrows = new IdentityHashMap<>()
    private final Map<PaletteGroup, TitledPane> sections = new LinkedHashMap<>()
    private boolean anyRelated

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

    List<PaletteItem> getStripTools() { stripTools }
    void setStripTools(List<PaletteItem> tools) {
        stripTools = tools
        showTop()
    }

    BooleanProperty concertinaProperty() { concertinaProperty }
    boolean isConcertina() { concertinaProperty.get() }
    void setConcertina(boolean on) {
        concertinaProperty.set(on)
        if (!on) return
        closeOthers(sections.find { group, pane -> pane.expanded && !group.pinned }?.key)
        getModel()?.groups?.each { group -> closeOthers(group.items?.find { it.expanded && !it.pinned }, group.items) }
    }

    /** Close every group but this one and those that stay open anyway. */
    private void closeOthers(PaletteGroup open) {
        sections.each { group, pane -> if (!group.is(open) && !group.pinned && pane.collapsible) pane.expanded = false }
    }

    /** The same for the related tools of the items beside this one. */
    private void closeOthers(PaletteItem open, List<PaletteItem> beside) {
        beside?.each { if (!it.is(open) && !it.pinned) expandArrows[it]?.selected = false }
    }

    void setSelectTools(boolean select) {
        selectTools = select
        showTop()
    }

    private void showTop() {
        arrowButton = null
        def rows = []
        stripMarkers.clear()
        if (stripActions != null || stripTools) rows << buildStrip()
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
        stripActions?.each { Action action ->
            def b = new IconButton(action: action, iconSize: 16d)
            b.contentDisplay = ContentDisplay.GRAPHIC_ONLY
            b.styleClass.add('palette-item')
            b.accessibleText = action.name
            b.tooltip = new Tooltip(action.name)
            strip.items.add(b)
        }
        stripTools?.each { strip.items.add(buildStripTool(it)) }
        strip
    }

    private Node buildStripTool(PaletteItem first) {
        def choices = [first] + (first.items ?: [])
        def current = first.current ?: first
        def main = new Button()
        main.styleClass.add('palette-item')
        dragOut(main) { current }
        main.setOnAction { activate(current) }
        def show = {
            main.graphic = iconFor(current.icon)
            if (!main.graphic) main.text = current.label
            main.accessibleText = current.label
            main.tooltip = new Tooltip(current.tooltip ? "$current.label: $current.tooltip".toString() : current.label)
            main.disable = !current.enabled
        }
        stripMarkers << {
            def tool = getSelectedTool()
            if (tool != null && !tool.is(current) && choices.any { it.is(tool) }) {
                current = first.current = tool
                show()
            }
            main.pseudoClassStateChanged(SELECTED, tool != null && current.is(tool))
        }
        show()
        if (choices.size() == 1) return main

        def more = new MenuButton()
        more.maxHeight = Double.MAX_VALUE
        more.styleClass.add('palette-drop-down')
        more.accessibleText = "More like ${first.label}".toString()
        more.items.addAll(choices.collect { PaletteItem choice ->
            def entry = new MenuItem(choice.label, iconFor(choice.icon))
            entry.disable = !choice.enabled
            entry.setOnAction { if (!choice.is(getSelectedTool())) activate(choice) }
            entry
        })
        new HBox(main, more)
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
        // Whoever has just clicked a tool has the focus here, so Escape has to work here too
        addEventHandler(KeyEvent.KEY_PRESSED) { KeyEvent e ->
            if (e.code != KeyCode.ESCAPE || getSelectedTool() == null) return
            setSelectedTool(null)
            e.consume()
        }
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
        defaultMarkers.clear()
        expandArrows.clear()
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
                    graphic = item instanceof PaletteItem ? iconFor(((PaletteItem) item).icon) : null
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
        sections.clear()
        anyRelated = model?.groups?.any { it.items?.any { it.items } }
        if (!model) return
        model.groups?.each { PaletteGroup group ->
            def pane = buildGroup(group)
            sections[group] = pane
            titledPaneContainer.children.add(pane)
        }
        setConcertina(isConcertina())
    }

    /**
     * Builds a collapsible TitledPane for a PaletteGroup.
     * Used by the TITLED_PANE rendering strategy.
     */
    protected TitledPane buildGroup(PaletteGroup group) {
        def content = new VBox(2)
        content.styleClass.add("palette-group-content")
        group.items?.each { PaletteItem item ->
            content.children.add(item.items ? buildRelatedTools(item, group.items) : inLine(buildItemButton(item)))
        }
        def tp = new TitledPane(group.label, content)
        tp.graphic = buildHeader(group, tp)
        tp.contentDisplay = ContentDisplay.GRAPHIC_ONLY
        if (group.icon) tp.styleClass.add("palette-group-with-icon")
        tp.expanded = group.expanded
        tp.collapsible = group.collapsible
        tp.styleClass.add("palette-group")
        tp.expandedProperty().addListener({ ObservableValue obs, oldV, open ->
            group.expanded = open
            if (open && isConcertina()) closeOthers(group)
        } as ChangeListener<Boolean>)
        markWhenClosed(tp, tp.expandedProperty(), group.items)
        return tp
    }

    /** The icon and name, and a pin at the far end. */
    private Node buildHeader(PaletteGroup group, TitledPane pane) {
        def name = new Label(group.label)
        name.styleClass.add("palette-group-name")
        if (group.icon) name.graphic = iconFor(group.icon)
        def space = new javafx.scene.layout.Region()
        HBox.setHgrow(space, Priority.ALWAYS)

        def pinArea = buildPin(group.label, group.pinned) { boolean on ->
            group.pinned = on
            // Back to one open section, and the one just unpinned is the one being used
            if (!on && isConcertina()) closeOthers(group)
        }
        pinArea.visibleProperty().bind(pane.expandedProperty().and(pane.collapsibleProperty()).and(concertinaProperty))

        def header = new HBox(4, name, space, pinArea)
        header.alignment = Pos.CENTER_LEFT
        // A title is only as wide as it needs to be, so stretch it to put the pin at the end
        header.prefWidthProperty().bind(pane.widthProperty().subtract(group.icon ? 14 : 34))

        def oneAtATime = new CheckMenuItem('Open one section at a time')
        oneAtATime.setOnAction { setConcertina(oneAtATime.selected) }
        def menu = new ContextMenu(oneAtATime)
        menu.setOnShowing { oneAtATime.selected = isConcertina() }
        header.setOnContextMenuRequested { e ->
            menu.show(header, e.screenX, e.screenY)
            e.consume()
        }
        header
    }

    /** A pin that keeps something open. It shows its state, and tells onPin when it changes. */
    private static Node buildPin(String label, boolean pinned, Closure onPin) {
        def pin = new ToggleButton(null, new Icon(iconName: 'pin', size: 11))
        pin.styleClass.add("palette-pin")
        pin.selected = pinned
        def describe = {
            pin.accessibleText = pin.selected ? "Unpin $label".toString() : "Keep $label open".toString()
            pin.tooltip = new Tooltip(pin.selected ? 'Pinned open. Click to unpin' : 'Keep open when another is opened')
            pin.graphic.rotate = pin.selected ? 0 : 40
        }
        describe()
        pin.setOnAction {
            describe()
            onPin(pin.selected)
        }
        // A header opens and closes its section when the mouse comes up, and that isn't meant for it.
        // Stopped around the pin, not on it, or the pin itself would miss the click.
        def area = new javafx.scene.layout.StackPane(pin)
        area.addEventHandler(MouseEvent.MOUSE_RELEASED) { it.consume() }
        area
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
        b.graphic = iconFor(item.icon)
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
        defaultMarkers*.call()
        stripMarkers*.call()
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

    /** Leaves room for the arrow that other items have, so that all the icons line up. */
    private Node inLine(Button button) {
        if (!anyRelated) return button
        HBox.setHgrow(button, Priority.ALWAYS)
        def gap = new javafx.scene.layout.Region()
        gap.styleClass.add('palette-expand-gap')
        new HBox(gap, button)
    }

    /**
     * The item's own button, after an arrow that opens the related tools underneath: > closed, V open.
     * Opening it closes those of the items beside it, as groups do, and a pin keeps it open.
     * With selectTools on, picking a related tool puts it in the item's place, and the item in the list.
     */
    protected Node buildRelatedTools(PaletteItem item, List<PaletteItem> beside = null) {
        def related = new VBox(2)
        related.styleClass.add("palette-related")
        related.managedProperty().bind(related.visibleProperty())

        def arrow = new ToggleButton(null, new Icon(iconName: 'expand', size: 9))
        arrow.accessibleText = "More like ${item.label}".toString()
        arrow.styleClass.add("palette-expand")
        arrow.disable = !item.enabled
        arrow.maxHeight = Double.MAX_VALUE
        arrow.selected = item.expanded
        expandArrows[item] = arrow
        related.visibleProperty().bind(arrow.selectedProperty())
        arrow.graphic.rotateProperty().bind(javafx.beans.binding.Bindings.when(arrow.selectedProperty()).then(0).otherwise(-90))

        def pinArea = buildPin(item.label, item.pinned) { boolean on ->
            item.pinned = on
            if (!on && isConcertina()) closeOthers(item, beside)
        }
        pinArea.visibleProperty().bind(arrow.selectedProperty().and(concertinaProperty))
        pinArea.managedProperty().bind(pinArea.visibleProperty())

        def choices = [item] + item.items
        def nodes = choices.collect { PaletteItem it ->
            def node = it.items && !it.is(item) ? buildRelatedTools(it, item.items) : buildItemButton(it)
            HBox.setHgrow(node, Priority.ALWAYS)
            node
        }
        def row = new HBox()
        // The one picked last takes the row, and the others are listed under it in their usual order
        def arrange = {
            int at = choices.findIndexOf { it.is(item.current ?: item) }
            if (at < 0) at = 0
            if (row.children.size() > 1 && row.children[1].is(nodes[at])) return
            boolean focused = nodes.any { it.focused }
            row.children.clear()
            related.children.setAll(nodes.withIndex().findAll { node, i -> i != at }*.first)
            row.children.setAll(arrow, nodes[at], pinArea)
            if (focused) nodes[at].requestFocus()
        }
        arrange()
        defaultMarkers << {
            def tool = getSelectedTool()
            // One with a list of its own stays where it is
            if (tool != null && choices.any { it.is(tool) && (it.is(item) || !it.items) }) item.current = tool
            arrange()
        }
        row.styleClass.add("palette-expand-row")
        row.pseudoClassStateChanged(EXPANDED, item.expanded)
        arrow.selectedProperty().addListener({ ObservableValue obs, oldV, open ->
            item.expanded = open
            row.pseudoClassStateChanged(EXPANDED, open)
            if (open && isConcertina()) closeOthers(item, beside)
        } as ChangeListener<Boolean>)
        markWhenClosed(row, arrow.selectedProperty(), item.items.findAll { it.items })
        return new VBox(row, related)
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    /** A built-in icon by name, or an image on the classpath. Override it to use icons of your own. */
    protected Node iconFor(String icon) {
        if (!icon) return null
        if (Icon.isBuiltIn(icon)) return new Icon(iconName: icon, size: 16)
        def url = getClass().getResource(icon)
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
