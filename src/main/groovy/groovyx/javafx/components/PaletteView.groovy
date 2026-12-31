/*
 * SPDX-License-Identifier: Apache-2.0
 *
 * Copyright 2011-2024 the original author or authors.
 */
package groovyx.javafx.components

import groovyx.javafx.components.palette.PaletteGroup
import groovyx.javafx.components.palette.PaletteItem
import groovyx.javafx.components.palette.PaletteModel
import javafx.beans.property.ObjectProperty
import javafx.beans.property.SimpleObjectProperty
import javafx.beans.value.ChangeListener
import javafx.beans.value.ObservableValue
import javafx.geometry.Pos
import javafx.scene.control.*
import javafx.scene.image.Image
import javafx.scene.image.ImageView
import javafx.scene.layout.BorderPane
import javafx.scene.layout.VBox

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
 */
class PaletteView extends BorderPane {

    enum Mode { CREATE, EXPLORE }

    /**
     * Rendering strategy for the palette content.
     * TREE_VIEW: TreeView with mode rail (default).
     * TITLED_PANE: VBox of collapsible TitledPanes with button items.
     */
    enum RenderStrategy { TREE_VIEW, TITLED_PANE }

    final ObjectProperty<Mode> modeProperty = new SimpleObjectProperty<>(Mode.CREATE)
    final ObjectProperty<PaletteModel> modelProperty = new SimpleObjectProperty<>(null)

    /** Rendering strategy — can be changed at any time; the view is rebuilt. */
    RenderStrategy renderStrategy = RenderStrategy.TREE_VIEW

    /** Fires on single selection of a leaf item (TREE_VIEW strategy). */
    Closure onItemSelected

    /** Fires on activation of a leaf item (double-click, Enter, or button click). */
    Closure onItemActivated

    // ---- TREE_VIEW UI parts
    private final ToggleButton createBtn = new ToggleButton("Create")
    private final ToggleButton exploreBtn = new ToggleButton("Explore")
    private final TreeView<Object> tree = new TreeView<>()
    private final TreeItem<Object> root = new TreeItem<>("ROOT")

    // ---- TITLED_PANE UI parts
    private final VBox titledPaneContainer = new VBox(6)

    PaletteView() {
        buildUI()
        wire()
    }

    void setModel(PaletteModel model) { modelProperty.set(model) }
    PaletteModel getModel() { modelProperty.get() }

    void setRenderStrategy(RenderStrategy strategy) {
        if (strategy == null || strategy == renderStrategy) return
        renderStrategy = strategy
        setTop(null)
        setLeft(null)
        buildUI()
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
        def tb = new ToolBar(expandAllBtn, collapseAllBtn)
        setTop(tb)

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

        if (renderStrategy == RenderStrategy.TREE_VIEW) {
            tree.selectionModel.selectedItemProperty().addListener({ ObservableValue obs, oldV, newV ->
                def v = newV?.value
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
                gItem.children.add(new TreeItem<Object>(it))
            }
            root.children.add(gItem)
        }

        tree.setCellFactory { tv ->
            new TreeCell<Object>() {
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
                }
            }
        }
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
            content.children.add(buildItemButton(item))
        }
        def tp = new TitledPane(group.label, content)
        tp.expanded = group.expanded
        tp.collapsible = group.collapsible
        tp.styleClass.add("palette-group")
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
        if (item.icon) {
            def url = getClass().getResource(item.icon)
            if (url) {
                def iv = new ImageView(new Image(url.toExternalForm()))
                iv.styleClass.add("palette-item-icon")
                b.graphic = iv
            }
        }
        b.setOnAction { onItemActivated?.call(item) }
        return b
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    private static void expandAll(TreeItem<?> item, boolean expanded) {
        if (item == null) return
        item.expanded = expanded
        item.children?.each { expandAll(it, expanded) }
    }
}
