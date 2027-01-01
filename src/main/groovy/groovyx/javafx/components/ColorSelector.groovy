/*
 * SPDX-License-Identifier: Apache-2.0
 */
package groovyx.javafx.components

import groovyx.javafx.appsupport.Dialogs
import javafx.beans.InvalidationListener
import javafx.beans.property.ObjectProperty
import javafx.beans.property.SimpleObjectProperty
import javafx.collections.ListChangeListener
import javafx.collections.WeakListChangeListener
import javafx.css.PseudoClass
import javafx.scene.control.Button
import javafx.scene.control.ButtonType
import javafx.scene.control.Dialog
import javafx.scene.control.Label
import javafx.scene.control.Tooltip
import javafx.scene.layout.FlowPane
import javafx.scene.layout.GridPane
import javafx.scene.layout.VBox
import javafx.scene.paint.Color

/**
 * Chooses a colour in one click: a grid of swatches, the ones used lately, the default, or any other through a dialog.
 *
 * <pre>{@code colorSelector(value: shape.fill, onSelect: { colour -> shape.fill = colour })}</pre>
 *
 * <p>A null value is the default, whatever that means where it is used. {@code onSelect} is called once for each choice
 * and never while a colour is still being looked for, so a choice makes one undo step. {@link ColorButton} shows this
 * under a button, and {@link #ask} is the dialog alone. To mix a colour in place, see {@link ColorPanel}.</p>
 *
 * <p>Style classes: {@code groovyfx-color-selector}, {@code groovyfx-colour-swatch}, {@code groovyfx-colour-command}.</p>
 */
class ColorSelector extends VBox {

    private static final PseudoClass SELECTED = PseudoClass.getPseudoClass('selected')
    static final int COLUMNS = 8

    /** Greys, then each colour pale, light, plain and dark, in rows of {@link #COLUMNS}. */
    static final Map<String, Color> STANDARD = standard()

    private final ObjectProperty<Color> value = new SimpleObjectProperty<>(this, 'value')
    private final GridPane grid = new GridPane()
    private final FlowPane recentBox = new FlowPane(3d, 3d)
    private final Label recentHeading = new Label('Recent')
    private final Button defaultButton = command('Default') { choose(null) }
    private final Button customButton = command('Custom\u2026') { custom() }
    private final ListChangeListener recentListener = { showRecent() } as ListChangeListener

    /** Called with the colour that was chosen, or null for the default. */
    Closure onSelect
    /** Called before the dialog opens, to close what this is in. */
    Closure beforeDialog
    /** Title of the dialog. */
    String title = 'Colour'
    /** Whether the dialog offers see-through colours. */
    boolean showOpacity

    ColorSelector() {
        super(6d)
        styleClass.add('groovyfx-color-selector')
        grid.hgap = 3
        grid.vgap = 3
        recentBox.prefWrapLength = COLUMNS * 25
        recentHeading.styleClass.add('groovyfx-colour-heading')
        [recentHeading, recentBox].each {
            it.visibleProperty().bind(javafx.beans.binding.Bindings.isNotEmpty(recentBox.children))
            it.managedProperty().bind(it.visibleProperty())
        }
        defaultButton.managedProperty().bind(defaultButton.visibleProperty())
        children.addAll(grid, recentHeading, recentBox, defaultButton, customButton)
        setPalette(STANDARD)
        showRecent()
        ColorPanel.recent.addListener(new WeakListChangeListener(recentListener))   // the list outlives this
        value.addListener({ mark() } as InvalidationListener)
    }

    private static Map<String, Color> standard() {
        def all = new LinkedHashMap<String, Color>()
        [White: '#ffffff', 'Grey 1': '#f1f3f5', 'Grey 2': '#dee2e6', 'Grey 3': '#bdc3c9', 'Grey 4': '#8b939b', 'Grey 5': '#5c636a',
         'Grey 6': '#343a40', Black: '#000000'].each { name, web -> all[name] = Color.web(web) }
        def base = [Red: '#d93025', Orange: '#e8710a', Yellow: '#f2b600', Green: '#2e9e4f', Teal: '#12858d', Blue: '#2b6cc4', Purple: '#7b4fc9', Pink: '#c93f86']
        [Pale: [Color.WHITE, 0.8d], Light: [Color.WHITE, 0.55d], '': [Color.WHITE, 0d], Dark: [Color.BLACK, 0.45d]].each { word, mix ->
            base.each { name, web -> all["$word $name".trim().toLowerCase().capitalize()] = Color.web(web).interpolate(mix[0], mix[1]) }
        }
        all.asImmutable()
    }

    private static Button command(String text, Closure work) {
        def b = new Button(text)
        b.styleClass.setAll('button', 'groovyfx-colour-command')
        b.maxWidth = Double.MAX_VALUE
        b.setOnAction { work.call() }
        b
    }

    /** Take a colour, as if the user had clicked it. */
    void choose(Color colour) {
        setValue(colour)
        ColorPanel.remember(colour)
        onSelect?.call(colour)
    }

    private void custom() {
        def owner = scene?.window
        while (owner instanceof javafx.stage.PopupWindow) owner = owner.ownerWindow
        beforeDialog?.call()
        def picked = ask(title: title, value: getValue(), owner: owner, showOpacity: showOpacity)
        if (picked != null) choose(picked)
    }

    /**
     * Ask for any colour in a dialog. Null when cancelled. Options: {@code title}, {@code value} to start from,
     * {@code showOpacity} (false), {@code owner} (a window, or any node in it).
     */
    static Color ask(Map options = [:]) {
        def panel = new ColorPanel()
        panel.showOpacity = options.showOpacity as boolean
        panel.palette = STANDARD.values()
        if (options.value != null) panel.value = options.value
        def dialog = new Dialog<ButtonType>()
        dialog.title = options.title ?: 'Colour'
        dialog.dialogPane.content = panel
        dialog.dialogPane.buttonTypes.addAll(ButtonType.OK, ButtonType.CANCEL)
        Dialogs.prepare(dialog, options.owner)
        dialog.showAndWait().orElse(null) == ButtonType.OK ? panel.value : null
    }

    private Button swatch(String name, Color colour) {
        def b = new Button()
        b.styleClass.setAll('groovyfx-colour-swatch')
        b.style = "-fx-background-color: ${ColorPanel.toHex(colour)};"
        b.accessibleText = name
        b.tooltip = new Tooltip(name)
        b.userData = colour
        b.setOnAction { choose(colour) }
        b
    }

    private void showRecent() {
        recentBox.children.setAll(ColorPanel.recent.take(COLUMNS).collect { swatch(ColorPanel.toHex(it), it) })
        mark()
    }

    private void mark() {
        (grid.children + recentBox.children).each { it.pseudoClassStateChanged(SELECTED, it.userData == getValue()) }
        defaultButton.pseudoClassStateChanged(SELECTED, getValue() == null)
    }

    ObjectProperty<Color> valueProperty() { value }
    Color getValue() { value.get() }
    void setValue(Color colour) { value.set(colour) }

    /** Colours by name, or a list of colours and text such as {@code '#1f77b4'}. */
    void setPalette(Object colours) {
        def named = colours instanceof Map ? colours : colours.collectEntries { [it instanceof Color ? ColorPanel.toHex(it) : it.toString(), it] }
        grid.children.clear()
        named.eachWithIndex { name, colour, i ->
            grid.add(swatch(name.toString(), colour instanceof Color ? colour : Color.web(colour.toString())), i % COLUMNS, i.intdiv(COLUMNS))
        }
        mark()
    }

    /** Put something of your own between the swatches and the default. */
    void addExtra(javafx.scene.Node node) { children.add(children.indexOf(defaultButton), node) }

    /** Whether the default can be chosen. */
    boolean isAllowDefault() { defaultButton.visible }
    void setAllowDefault(boolean allow) { defaultButton.visible = allow }

    String getDefaultText() { defaultButton.text }
    void setDefaultText(String text) { defaultButton.text = text }
}
