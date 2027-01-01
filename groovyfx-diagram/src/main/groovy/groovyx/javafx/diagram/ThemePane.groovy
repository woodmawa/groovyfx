/*
 * SPDX-License-Identifier: Apache-2.0
 */
package groovyx.javafx.diagram

import groovyx.javafx.appsupport.Dialogs
import javafx.beans.property.ObjectProperty
import javafx.beans.property.SimpleObjectProperty
import javafx.beans.value.ChangeListener
import javafx.geometry.Pos
import javafx.scene.control.Button
import javafx.scene.control.ComboBox
import javafx.scene.control.Label
import javafx.scene.layout.HBox
import javafx.scene.layout.VBox

/**
 * For choosing a {@link DiagramTheme}, and changing it by example: samples of the application's own elements are drawn in
 * it, and a {@link LookPane} changes those that are selected.
 *
 * <pre>{@code
 * def pane = new ThemePane([step: sampleStep, flow: sampleFlow], [DiagramTheme.PLAIN, warm], ownThemes)
 * pane.onChange = { theme -> newElements = theme }
 * pane.onSave = { List<DiagramTheme> own -> keep(own) }
 * }</pre>
 *
 * <p>{@code kindsOf} gives the kinds to look for in a theme, in order, when that isn't only the sample's own.</p>
 */
class ThemePane extends VBox {

    final DiagramSurface surface = new DiagramSurface()
    final LookPane look
    /** Called with the theme when the user has chosen or changed one. */
    Closure onChange
    /** Called with all the user's own themes after one is saved or deleted. */
    Closure onSave
    /** Asks for the name of a theme. Null when the user gave none. */
    Closure<String> askName = { String suggested -> Dialogs.prompt(title: 'Save the theme', owner: this, value: suggested, 'Name of the theme:') }

    private final Map<String, DiagramElement> samples
    private final List<DiagramTheme> builtIn
    private final List<DiagramTheme> own
    private final Closure<List<String>> kindsOf
    private final ComboBox<DiagramTheme> chooser = new ComboBox<>()
    private final Button delete = new Button('Delete theme')
    private final ObjectProperty<DiagramTheme> value = new SimpleObjectProperty<>(this, 'value')
    /** The theme as it was chosen, before the user changed a sample. */
    private DiagramTheme chosen
    private Map<String, DiagramTheme.Part> before
    private boolean showing

    ThemePane(Map<String, DiagramElement> samples, List<DiagramTheme> builtIn, List<DiagramTheme> own = [], Closure<List<String>> kindsOf = { [it] }) {
        super(10d)
        this.samples = samples
        this.builtIn = builtIn
        this.own = new ArrayList<>(own)
        this.kindsOf = kindsOf
        styleClass.add('diagram-theme-pane')
        chooser.id = 'themeChooser'
        chooser.prefWidth = 220
        chooser.setOnAction { if (!showing && chooser.value) { draw(chooser.value); tell() } }
        def saveAs = new Button('Save as\u2026')
        saveAs.id = 'themeSaveAs'
        saveAs.setOnAction { save() }
        delete.id = 'themeDelete'
        delete.setOnAction { remove() }
        def top = new HBox(8, new Label('Theme'), chooser, saveAs, delete)
        top.alignment = Pos.CENTER_LEFT

        samples.values().each {
            if (it instanceof DiagramShape) { it.movable = false; it.sizable = false; it.connectable = false }
            surface.load(it)
        }
        surface.deleteAction.onAction = { }
        surface.prefHeight = 230
        surface.minHeight = 150
        surface.lookup('.diagram-viewport').layoutBoundsProperty().addListener({ a, b, c -> surface.zoomToFit() } as ChangeListener)
        look = new LookPane(surface)
        look.nameOf = { DiagramElement e -> samples.find { it.value.is(e) }?.key ?: 'another' }
        def hint = new Label('To change the theme, click a shape or a line, or press Ctrl+A for all of them.')
        children.addAll(top, surface, hint, look)
        surface.revisionProperty().addListener({ a, b, c -> changed() } as ChangeListener)
        draw(builtIn[0])
    }

    DiagramTheme getValue() { value.get() }
    ObjectProperty<DiagramTheme> valueProperty() { value }
    List<DiagramTheme> getOwnThemes() { own.asImmutable() }

    /** Show a theme. It is offered in the list too, when it isn't one of those. */
    void setValue(DiagramTheme theme) { draw(theme ?: builtIn[0]) }

    private void draw(DiagramTheme theme) {
        chosen = theme
        samples.each { kind, e -> theme.apply(e, kindsOf.call(kind) as String[]) }
        before = now()
        surface.undoManager.clear()
        show(theme)
        look.refresh()
    }

    private Map<String, DiagramTheme.Part> now() { samples.collectEntries { kind, e -> [kind, DiagramTheme.partOf(e)] } }

    /** A sample looks different. Undoing that brings back the theme it was. */
    private void changed() {
        def parts = now()
        show(parts == before ? chosen : new DiagramTheme(chosen.name.endsWith(' (changed)') ? chosen.name : "$chosen.name (changed)".toString(), chosen.parts + parts))
        tell()
    }

    private void tell() { onChange?.call(getValue()) }

    private void show(DiagramTheme theme) {
        showing = true
        try {
            value.set(theme)
            def all = builtIn + own
            chooser.items.setAll(theme in all ? all : all + theme)
            chooser.value = theme
            delete.disable = !(theme in own)
        } finally {
            showing = false
        }
    }

    private void save() {
        def name = askName.call(getValue().name.replace(' (changed)', ''))?.trim()
        if (!name) return
        if (builtIn.any { it.name.equalsIgnoreCase(name) }) {
            Dialogs.alert(title: 'Save the theme', owner: this, "'$name' comes with the application. Choose another name.")
            return
        }
        def theme = getValue().named(name)
        own.removeAll { it.name.equalsIgnoreCase(name) }
        own << theme
        draw(theme)
        onSave?.call(ownThemes)
        tell()
    }

    private void remove() {
        own.remove(getValue())
        draw(builtIn[0])
        onSave?.call(ownThemes)
        tell()
    }
}
