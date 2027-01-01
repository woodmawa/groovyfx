/*
 * SPDX-License-Identifier: Apache-2.0
 */
package groovyx.javafx.diagram

import groovy.transform.CompileStatic
import groovyx.javafx.appsupport.Dialogs
import groovyx.javafx.components.ColorButton
import javafx.beans.InvalidationListener
import javafx.scene.Node
import javafx.scene.control.ButtonType
import javafx.scene.control.CheckBox
import javafx.scene.control.Dialog
import javafx.scene.control.Label
import javafx.scene.control.RadioButton
import javafx.scene.control.Slider
import javafx.scene.control.ToggleGroup
import javafx.scene.layout.GridPane
import javafx.scene.layout.HBox
import javafx.scene.paint.Color

/** What the menus and the {@link LookPane} do to the selection. Each is one undo step. */
@CompileStatic
final class DiagramLooks {

    private DiagramLooks() {}

    static Color solid(Color c) { c == null ? null : new Color(c.red, c.green, c.blue, 1d) }

    static Color withOpacity(Color c, double opacity) { c == null ? null : new Color(c.red, c.green, c.blue, Math.max(0d, Math.min(1d, opacity))) }

    /** A darker shade of a fill, for the line around it. */
    static Color lineFor(Color fill) { fill == null ? null : solid(fill).deriveColor(0, 1.2d, 0.6d, 1) }

    /** Colour the selected shapes. How transparent each one is stays as it was. */
    static void fill(DiagramSurface surface, Color colour, boolean lineToo) {
        List<DiagramShape> chosen = surface.selectedShapes
        surface.edit('Fill colour') {
            chosen.each { DiagramShape s ->
                s.fill = colour != null && s.fill != null ? withOpacity(colour, colour.opacity * s.fill.opacity) : colour
                if (lineToo) s.stroke = lineFor(colour)
            }
        }
    }

    /** From 0, solid, to 1, which can't be seen. A shape without a fill of its own keeps the colour it shows. */
    static void transparency(DiagramSurface surface, double amount) {
        List<DiagramShape> chosen = surface.selectedShapes
        surface.edit('Transparency') {
            chosen.each { DiagramShape s ->
                if (s.fill == null && amount <= 0) return
                s.fill = withOpacity(s.shownColour, 1 - amount)
                if (s.look.fadeTo != null) s.look = s.look.change(fadeTo: withOpacity(s.look.fadeTo, 1 - amount))
            }
        }
    }

    static double transparencyOf(DiagramShape s) { s?.fill == null ? 0d : 1 - s.fill.opacity }

    /** Ask for a second colour to fade to, and how transparent the fill should be. */
    static void askFade(DiagramSurface surface) {
        List<DiagramShape> chosen = surface.selectedShapes
        if (!chosen) return
        DiagramShape first = chosen[0]
        CheckBox use = new CheckBox('Use a gradient')
        use.selected = first.look.fadeTo != null
        ColorButton from = new ColorButton(title: 'First colour', allowDefault: false, value: solid(first.shownColour))
        ColorButton to = new ColorButton(title: 'Second colour', allowDefault: false, value: solid(first.look.fadeTo) ?: Color.WHITE)
        ToggleGroup way = new ToggleGroup()
        RadioButton down = new RadioButton('Top to bottom'), across = new RadioButton('Left to right')
        [down, across].each { RadioButton b -> b.toggleGroup = way }
        (first.look.fadeAcross ? across : down).selected = true
        [from, to, down, across].each { Node n -> n.disableProperty().bind(use.selectedProperty().not()) }
        Slider slider = new Slider(0, 100, transparencyOf(first) * 100)
        HBox amount = percent(slider)

        GridPane grid = new GridPane()
        grid.hgap = 10
        grid.vgap = 10
        grid.add(use, 0, 0, 2, 1)
        grid.addRow(1, new Label('From'), from)
        grid.addRow(2, new Label('To'), to)
        grid.addRow(3, new Label('Direction'), new HBox(12, down, across))
        grid.addRow(4, new Label('Transparency'), amount)
        Dialog<ButtonType> dialog = new Dialog<>()
        dialog.title = 'Gradient and transparency'
        dialog.dialogPane.content = grid
        dialog.dialogPane.buttonTypes.addAll(ButtonType.OK, ButtonType.CANCEL)
        Dialogs.prepare(dialog, surface)
        if (dialog.showAndWait().orElse(null) != ButtonType.OK) return
        fade(surface, use.selected ? from.value : null, use.selected ? to.value : null, across.selected, slider.value / 100)
    }

    /** Have the fills go from one colour to another. With no second colour they are plain again. */
    static void fade(DiagramSurface surface, Color from, Color to, boolean across, double transparency) {
        List<DiagramShape> chosen = surface.selectedShapes
        surface.edit('Gradient') {
            chosen.each { DiagramShape s ->
                Color start = to == null ? s.fill : from
                if (start == null && transparency > 0) start = s.shownColour
                s.fill = withOpacity(start, 1 - transparency)
                s.look = s.look.change(fadeTo: withOpacity(to, 1 - transparency), fadeAcross: to != null && across ? true : null)
            }
        }
    }

    /** A slider from 0 to 100 with its number beside it. */
    static HBox percent(Slider slider) {
        Label text = new Label()
        text.minWidth = 38
        InvalidationListener show = { text.text = "${Math.round(slider.value)}%" } as InvalidationListener
        slider.valueProperty().addListener(show)
        show.invalidated(null)
        HBox box = new HBox(6, slider, text)
        box.alignment = javafx.geometry.Pos.CENTER_LEFT
        box
    }
}
