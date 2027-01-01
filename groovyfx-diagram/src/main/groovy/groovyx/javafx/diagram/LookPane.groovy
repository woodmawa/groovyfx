/*
 * SPDX-License-Identifier: Apache-2.0
 */
package groovyx.javafx.diagram

import groovyx.javafx.components.ColorButton
import groovyx.javafx.components.Icon
import groovyx.javafx.components.Popover
import javafx.beans.InvalidationListener
import javafx.beans.value.ChangeListener
import javafx.css.PseudoClass
import javafx.geometry.Pos
import javafx.scene.Node
import javafx.scene.control.Button
import javafx.scene.control.ComboBox
import javafx.scene.control.Label
import javafx.scene.control.MenuButton
import javafx.scene.control.MenuItem
import javafx.scene.control.Slider
import javafx.scene.control.ToggleButton
import javafx.scene.control.Tooltip
import javafx.scene.layout.FlowPane
import javafx.scene.layout.GridPane
import javafx.scene.layout.HBox
import javafx.scene.layout.VBox
import javafx.scene.paint.Color
import javafx.scene.shape.Line
import javafx.scene.shape.LineTo
import javafx.scene.shape.MoveTo
import javafx.scene.shape.Path
import javafx.scene.shape.QuadCurveTo
import javafx.scene.text.Font

/**
 * Everything about how the selected elements look, in one place: an appearance to copy, lettering, fill and border.
 *
 * <pre>{@code borderPane.bottom = new LookPane(surface) }</pre>
 *
 * <p>It shows the first selected element and changes all of them, as one undo step each time. For an app that lists
 * appearances under better names, set {@code nameOf}: {@code { element -> String }}.</p>
 */
class LookPane extends VBox {

    private static final List<Double> SIZES = [6, 7, 8, 9, 10, 11, 12, 14, 16, 18, 20, 24, 28, 36, 48]*.toDouble()
    private static final PseudoClass SELECTED = PseudoClass.getPseudoClass('selected')
    private static final String NORMAL = 'Default'
    private static List<String> families

    final DiagramSurface surface
    /** What to call the appearance of an element in the list. */
    Closure<String> nameOf = { DiagramElement e -> e.id ?: 'Another element' }

    private final ComboBox<Appearance> existing = new ComboBox<>()
    private final ComboBox<String> family = new ComboBox<>()
    private final ComboBox<Object> size = new ComboBox<>()
    private final ToggleButton bold = toggle('B', 'Bold', '-fx-font-weight: bold')
    private final ToggleButton italic = toggle('I', 'Italic', '-fx-font-style: italic')
    private final ColorButton textColour = new ColorButton(icon: letter(), title: 'Font colour')
    final ColorButton fillButton, lineButton
    private final Slider transparency = new Slider(0, 100, 0)
    private final MenuButton width = new MenuButton(), style = new MenuButton()
    private final Button corner = new Button()
    private final Popover corners = new Popover(title: 'Corners')
    private final GridPane cornerGrid = new GridPane()
    private final VBox fillGroup
    private boolean showing

    /** The looks of one element, for giving to others. */
    private static class Appearance {
        String name
        Color fill, stroke
        DiagramLook look
        @Override String toString() { name }
    }

    LookPane(DiagramSurface surface) {
        super(10d)
        this.surface = surface
        styleClass.add('diagram-look-pane')
        existing.id = 'lookExisting'
        existing.promptText = 'Choose one'
        existing.prefWidth = 190
        existing.setOnShowing { existing.items.setAll(appearances()) }
        def apply = new Button('Apply')
        apply.id = 'lookApply'
        apply.disableProperty().bind(existing.valueProperty().isNull())
        apply.setOnAction { copy(existing.value) }

        family.id = 'lookFamily'
        family.prefWidth = 170
        family.setOnShowing { if (family.items.size() <= 1) family.items.setAll([NORMAL] + (families = families ?: Font.families)) }
        family.setOnAction { change('Font', fontFamily: family.value == NORMAL ? null : family.value) }
        size.id = 'lookSize'
        size.prefWidth = 100
        size.items.setAll([NORMAL] + SIZES.collect { number(it) })
        size.setOnAction { change('Font size', fontSize: size.value == NORMAL || size.value == null ? null : size.value as double) }
        bold.id = 'lookBold'
        bold.setOnAction { change('Bold', bold: bold.selected ? true : null) }
        italic.id = 'lookItalic'
        italic.setOnAction { change('Italic', italic: italic.selected ? true : null) }
        textColour.id = 'lookTextColour'
        textColour.onSelect = { Color c -> change('Font colour', textColour: c) }

        fillButton = DiagramMenus.fillButton(surface)
        fillButton.id = 'lookFill'
        lineButton = DiagramMenus.lineButton(surface)
        lineButton.id = 'lookLine'
        [fillButton, lineButton].each { it.text = null }
        transparency.id = 'lookTransparency'
        transparency.prefWidth = 120
        transparency.blockIncrement = 10
        transparency.valueChangingProperty().addListener({ obs, was, now -> if (!now) setTransparency() } as ChangeListener)
        transparency.valueProperty().addListener({ obs, was, now -> if (!transparency.valueChanging) setTransparency() } as ChangeListener)

        width.id = 'lookWidth'
        width.tooltip = new Tooltip('Line width')
        width.items.setAll([item('Default', null) { change('Line width', lineWidth: null) }] + DiagramLook.WIDTHS.collect { w ->
            item(number(w), sample(w, DiagramLook.LineStyle.SOLID)) { change('Line width', lineWidth: w) }
        })
        style.id = 'lookStyle'
        style.tooltip = new Tooltip('Line style')
        style.items.setAll([item('Default', null) { change('Line style', lineStyle: null) }] + (DiagramLook.LineStyle.values() as List).collect { s ->
            item(s.name().toLowerCase().replace('_', ' ').capitalize(), sample(1.5d, s)) { change('Line style', lineStyle: s) }
        })
        corner.id = 'lookCorner'
        corner.tooltip = new Tooltip('Corner style')
        corner.accessibleText = 'Corner style'
        cornerGrid.hgap = 4
        cornerGrid.vgap = 4
        DiagramLook.CORNERS.eachWithIndex { r, i ->
            def b = new ToggleButton(null, cornerPicture(r, 24))
            b.userData = r
            b.id = "corner$i"
            b.accessibleText = r == 0 ? 'Square' : "Rounded by ${number(r)}"
            b.tooltip = new Tooltip(b.accessibleText)
            b.setOnAction { corners.hide(); change('Corner style', corner: r) }
            cornerGrid.add(b, i % 3, i.intdiv(3))
        }
        corners.add(cornerGrid)
        corner.setOnAction { corners.toggle(corner) }

        fillGroup = group('Fill', fillButton, new Label('Transparency'), DiagramLooks.percent(transparency))
        def parts = new FlowPane(28, 10, group('Fonts', family, size, bold, italic, textColour), fillGroup,
                group('Border', lineButton, width, style, corner))
        def top = new HBox(8, new Label('Select an existing appearance'), existing, apply)
        top.alignment = Pos.CENTER_LEFT
        children.addAll(top, parts)

        surface.selection.addListener({ refresh() } as InvalidationListener)
        surface.revisionProperty().addListener({ a, b, c -> refresh() } as ChangeListener)
        refresh()
    }

    private static VBox group(String title, Node... parts) {
        def heading = new Label(title)
        heading.styleClass.add('diagram-look-heading')
        def row = new HBox(5, parts)
        row.alignment = Pos.CENTER_LEFT
        new VBox(4, heading, row)
    }

    private static ToggleButton toggle(String letter, String name, String css) {
        def b = new ToggleButton(letter)
        b.style = css
        b.accessibleText = name
        b.tooltip = new Tooltip(name)
        b.minWidth = 28
        b
    }

    private static Node letter() {
        def l = new Label('A')
        l.style = '-fx-font-weight: bold; -fx-padding: 0;'
        l
    }

    private static MenuItem item(String text, Node picture, Closure work) {
        def m = new MenuItem(text, picture)
        m.setOnAction { work.call() }
        m
    }

    private static String number(double d) { d == Math.rint(d) ? (d as long).toString() : d.toString() }

    private static Node sample(double width, DiagramLook.LineStyle style) {
        def l = new Line(0, 0, 54, 0)
        l.styleClass.add('diagram-look-sample')
        l.strokeWidth = width
        l.strokeDashArray.setAll(style.dashesFor(width))
        l
    }

    /** The top left corner of a box. */
    private static Node cornerPicture(double radius, double box) {
        double r = Math.min(box - 4, radius * 0.8)
        def p = new Path(new MoveTo(1, box), new LineTo(1, 1 + r), new QuadCurveTo(1, 1, 1 + r, 1), new LineTo(box, 1))
        p.styleClass.add('diagram-look-sample')
        p.strokeWidth = 2
        new javafx.scene.Group(p)
    }

    // ---- changing

    private void change(Map<String, ?> values, String label) {
        if (!showing && !surface.selection.empty) surface.changeLook(values, label)
    }

    private void setTransparency() {
        if (showing || !surface.selectedShapes) return
        double to = Math.round(transparency.value) / 100d
        if (Math.abs(to - DiagramLooks.transparencyOf(surface.selectedShapes[0])) > 0.004) DiagramLooks.transparency(surface, to)
    }

    /** The default, and each different appearance on the diagram. */
    List<Appearance> appearances() {
        def found = [new Appearance(name: NORMAL, look: DiagramLook.DEFAULT)]
        (surface.shapes + surface.connectors).each { e ->
            def a = new Appearance(name: 'Like ' + nameOf.call(e), fill: e instanceof DiagramShape ? e.fill : null, stroke: e.stroke, look: e.look)
            if (!found.any { it.fill == a.fill && it.stroke == a.stroke && it.look == a.look }) found << a
        }
        found
    }

    private void copy(Appearance a) {
        surface.edit('Appearance') {
            surface.selection.each { e ->
                if (e instanceof DiagramShape) e.fill = a.fill
                e.stroke = a.stroke
                e.look = a.look
            }
        }
    }

    // ---- showing

    /** Show the first selected element. Called by itself after every change to the surface. */
    void refresh() {
        showing = true
        try {
            def first = surface.selection ? surface.selection[0] : null
            def shape = surface.selectedShapes ? surface.selectedShapes[0] : null
            def look = first?.look ?: DiagramLook.DEFAULT
            setDisable(first == null)
            fillGroup.disable = shape == null
            corner.disable = !shape?.hasCorners()
            def name = look.fontFamily ?: NORMAL
            if (!(name in family.items)) family.items.add(name)
            family.value = name
            def points = look.fontSize == null ? NORMAL : number(look.fontSize)
            if (!(points in size.items)) size.items.add(points)
            size.value = points
            bold.selected = look.bold
            italic.selected = look.italic
            textColour.value = look.textColour
            if (!transparency.valueChanging) transparency.value = DiagramLooks.transparencyOf(shape) * 100
            width.graphic = sample(look.lineWidth ?: 1, DiagramLook.LineStyle.SOLID)
            def dashed = first instanceof DiagramConnector && first.dashed
            style.graphic = sample(1.5, look.lineStyle ?: (dashed ? DiagramLook.LineStyle.DASHED : DiagramLook.LineStyle.SOLID))
            corner.graphic = new HBox(4, cornerPicture(look.corner ?: 0, 14), new Icon(iconName: 'expand', size: 9)).tap { alignment = Pos.CENTER }
            cornerGrid.children.each { it.selected = it.userData == (look.corner ?: 0d) }
        } finally {
            showing = false
        }
    }
}
