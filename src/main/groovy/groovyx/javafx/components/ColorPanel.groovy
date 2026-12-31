/*
 * SPDX-License-Identifier: Apache-2.0
 */
package groovyx.javafx.components

import javafx.beans.property.BooleanProperty
import javafx.beans.property.ObjectProperty
import javafx.beans.property.SimpleBooleanProperty
import javafx.beans.property.SimpleObjectProperty
import javafx.collections.FXCollections
import javafx.collections.ListChangeListener
import javafx.collections.ObservableList
import javafx.collections.WeakListChangeListener
import javafx.css.PseudoClass
import javafx.scene.AccessibleRole
import javafx.scene.control.Button
import javafx.scene.control.Label
import javafx.scene.control.Slider
import javafx.scene.control.TextField
import javafx.scene.input.KeyCode
import javafx.scene.layout.FlowPane
import javafx.scene.layout.HBox
import javafx.scene.layout.Pane
import javafx.scene.layout.VBox
import javafx.scene.paint.Color
import javafx.scene.paint.CycleMethod
import javafx.scene.paint.LinearGradient
import javafx.scene.paint.Stop
import javafx.scene.shape.Circle
import javafx.scene.shape.Rectangle

/**
 * Picks a colour: by eye, by number, from a palette, or from the ones used lately.
 *
 * <pre>{@code
 * colorPanel(id: 'fill', value: Color.STEELBLUE, palette: ['#1f77b4', '#ff7f0e', 'white'])
 * rectangle(width: 50, height: 50, fill: bind(fill.valueProperty()))
 * }</pre>
 *
 * <p>The hex box takes #rgb, #rrggbb, #rrggbbaa and colour names. {@code showOpacity: false}
 * leaves only solid colours. Lately used colours are shared by every panel in the application.
 * For a button that opens this panel, see {@link ColorField}.</p>
 *
 * <p>Style classes: {@code groovyfx-color-panel}, {@code groovyfx-colour-swatch},
 * {@code groovyfx-colour-square}, {@code groovyfx-colour-spectrum}, {@code groovyfx-colour-heading}.</p>
 */
class ColorPanel extends VBox {

    static final List<Color> DEFAULT_PALETTE = ['#000000', '#5f6368', '#bdc1c6', '#ffffff', '#c5221f', '#e8710a', '#f9ab00',
            '#188038', '#12858d', '#1a73e8', '#673ab7', '#c2185b'].collect { Color.web(it) }.asImmutable()

    private static final ObservableList<Color> RECENT = FXCollections.observableArrayList()
    private static final int RECENT_LIMIT = 10

    private static final PseudoClass INVALID = PseudoClass.getPseudoClass('invalid')
    private static final PseudoClass SELECTED = PseudoClass.getPseudoClass('selected')
    private static final double SQUARE_WIDTH = 240, SQUARE_HEIGHT = 130

    private final ObjectProperty<Color> value = new SimpleObjectProperty<>(this, 'value', Color.WHITE)
    private final BooleanProperty showOpacity = new SimpleBooleanProperty(this, 'showOpacity', true)
    private final ObservableList<Color> palette = FXCollections.observableArrayList(DEFAULT_PALETTE)

    private final Rectangle hueArea = new Rectangle(SQUARE_WIDTH, SQUARE_HEIGHT)
    private final Circle thumb = new Circle(6)
    private final Pane square = new Pane()
    private final Slider hueSlider = new Slider(0, 360, 0)
    private final Slider opacitySlider = new Slider(0, 100, 100)
    private final TextField hexField = new TextField()
    private final List<NumberField> channels = (1..3).collect { new NumberField(decimalPlaces: 0, min: 0d, max: 255d) }
    private final FlowPane paletteBox = new FlowPane(4d, 4d)
    private final FlowPane recentBox = new FlowPane(4d, 4d)
    private final ListChangeListener recentListener = { showSwatches() } as ListChangeListener

    // The panel's own idea of the colour. A grey has no hue, so it can't be read back from the value.
    private double hue, saturation, brightness
    private boolean updating

    ColorPanel() {
        super(8d)
        styleClass.add('groovyfx-color-panel')
        setAccessibleRole(AccessibleRole.PARENT)
        setMaxWidth(SQUARE_WIDTH)

        buildSquare()
        hueSlider.styleClass.add('groovyfx-colour-spectrum')
        hueSlider.accessibleText = 'Hue'
        hueSlider.valueProperty().addListener { o, before, now -> byEye { hue = now as double } }
        opacitySlider.accessibleText = 'Opacity'
        opacitySlider.valueProperty().addListener { o, before, now -> byEye {} }
        [hueSlider, opacitySlider].each { it.setOnMouseReleased { remember(getValue()) } }

        hexField.prefColumnCount = 7
        hexField.accessibleText = 'Hex colour'
        hexField.textProperty().addListener { o, before, now -> typed { parse(now as String) } }
        hexField.setOnAction { remember(getValue()) }
        channels.eachWithIndex { NumberField field, i ->
            field.prefColumnCount = 3
            field.accessibleText = ['Red', 'Green', 'Blue'][i]
            field.valueProperty().addListener { o, before, now ->
                typed {
                    def (r, g, b) = channels*.value.collect { it as int }
                    Color.rgb(r, g, b, opacity())
                }
            }
            field.setOnAction { remember(getValue()) }
        }

        def opacityRow = new HBox(8d, heading('Opacity'), opacitySlider)
        opacityRow.visibleProperty().bind(showOpacity)
        opacityRow.managedProperty().bind(showOpacity)
        def recentHeading = heading('Recent')
        recentHeading.visibleProperty().bind(recentBox.visibleProperty())
        recentHeading.managedProperty().bind(recentBox.visibleProperty())
        recentBox.managedProperty().bind(recentBox.visibleProperty())

        children.addAll(square, hueSlider, opacityRow,
                new HBox(6d, captioned('Hex', hexField), captioned('R', channels[0]), captioned('G', channels[1]), captioned('B', channels[2])),
                paletteBox, recentHeading, recentBox)

        palette.addListener({ showSwatches() } as ListChangeListener)
        RECENT.addListener(new WeakListChangeListener(recentListener))   // the list outlives the panel
        value.addListener { o, before, now -> show(now as Color) }
        showOpacity.addListener { o, before, now -> if (!now) setValue(getValue()) }
        show(getValue())
        showSwatches()
    }

    // ---- by eye

    private void buildSquare() {
        def across = new Rectangle(SQUARE_WIDTH, SQUARE_HEIGHT, fade(true, Color.WHITE, Color.TRANSPARENT))
        def down = new Rectangle(SQUARE_WIDTH, SQUARE_HEIGHT, fade(false, Color.TRANSPARENT, Color.BLACK))
        thumb.fill = Color.TRANSPARENT
        thumb.stroke = Color.WHITE
        thumb.strokeWidth = 2
        thumb.effect = new javafx.scene.effect.DropShadow(3, Color.BLACK)
        square.children.addAll(hueArea, across, down, thumb)
        square.styleClass.add('groovyfx-colour-square')
        square.setMaxSize(SQUARE_WIDTH, SQUARE_HEIGHT)
        square.clip = new Rectangle(SQUARE_WIDTH + 2, SQUARE_HEIGHT + 2)
        square.focusTraversable = true
        square.accessibleText = 'Saturation and brightness, change with the arrow keys'

        def pick = { e -> moveTo((e.x as double) / SQUARE_WIDTH, 1 - (e.y as double) / SQUARE_HEIGHT) }
        square.setOnMousePressed { e -> square.requestFocus(); pick(e) }
        square.setOnMouseDragged(pick)
        square.setOnMouseReleased { remember(getValue()) }
        square.setOnKeyPressed { e ->
            def step = [(KeyCode.LEFT): [-1, 0], (KeyCode.RIGHT): [1, 0], (KeyCode.UP): [0, 1], (KeyCode.DOWN): [0, -1]][e.code]
            if (!step) return
            moveTo(saturation + step[0] * 0.02d, brightness + step[1] * 0.02d)
            e.consume()
        }
    }

    private static LinearGradient fade(boolean across, Color from, Color to) {
        // fade to the same colour with no opacity, or the middle turns grey
        def clear = { Color c, Color other -> c == Color.TRANSPARENT ? Color.color(other.red, other.green, other.blue, 0) : c }
        new LinearGradient(0, 0, across ? 1 : 0, across ? 0 : 1, true, CycleMethod.NO_CYCLE,
                new Stop(0, clear(from, to)), new Stop(1, clear(to, from)))
    }

    private void moveTo(double newSaturation, double newBrightness) {
        byEye {
            saturation = Math.max(0d, Math.min(1d, newSaturation))
            brightness = Math.max(0d, Math.min(1d, newBrightness))
        }
    }

    private void byEye(Closure adjust) {
        if (updating) return
        adjust.call()
        change(Color.hsb(hue, saturation, brightness, opacity()), null)
    }

    private void typed(Closure<Color> read) {
        if (updating) return
        def colour = read.call()
        if (colour == null) return
        adopt(colour)
        change(colour, scene?.focusOwner)
    }

    /** Set the value and bring all but the control in use into line with it. */
    private void change(Color colour, Object inUse) {
        updating = true
        try {
            value.set(solidIfNeeded(colour))
        } finally {
            updating = false
        }
        refresh(inUse)
    }

    // ---- by value

    private void show(Color colour) {
        if (updating || colour == null) return
        adopt(colour)
        refresh(null)
    }

    private void adopt(Color colour) {
        if (colour.saturation > 0 && colour.brightness > 0) hue = colour.hue
        saturation = colour.saturation
        brightness = colour.brightness
    }

    private void refresh(Object inUse) {
        updating = true
        try {
            def colour = getValue()
            hueArea.fill = Color.hsb(hue, 1, 1)
            thumb.centerX = saturation * SQUARE_WIDTH
            thumb.centerY = (1 - brightness) * SQUARE_HEIGHT
            hueSlider.value = hue
            opacitySlider.value = colour.opacity * 100
            if (!hexField.is(inUse)) hexField.text = toHex(colour)
            def rgb = [colour.red, colour.green, colour.blue].collect { Math.round((it as double) * 255) as double }
            channels.eachWithIndex { field, i -> if (!field.is(inUse)) field.value = rgb[i] }
            markSelected()
        } finally {
            updating = false
        }
    }

    private double opacity() { getShowOpacity() ? opacitySlider.value / 100d : 1d }

    private Color solidIfNeeded(Color colour) {
        getShowOpacity() || colour == null || colour.opaque ? colour : Color.color(colour.red, colour.green, colour.blue)
    }

    private Color parse(String text) {
        def colour = null
        try {
            def typed = text.trim()
            colour = Color.web(typed ==~ /[0-9a-fA-F]{6}|[0-9a-fA-F]{8}/ ? "#$typed" : typed)
        } catch (IllegalArgumentException ignored) {
            // not a colour (yet)
        }
        hexField.pseudoClassStateChanged(INVALID, colour == null)
        colour
    }

    /** #RRGGBB, with AA on the end when the colour is not solid. */
    static String toHex(Color colour) {
        def parts = [colour.red, colour.green, colour.blue] + (colour.opaque ? [] : [colour.opacity])
        '#' + parts.collect { String.format('%02X', Math.round((it as double) * 255)) }.join('')
    }

    // ---- swatches

    /** Puts a colour at the front of the lately used ones. Choosing a swatch or letting go of a slider does this. */
    static void remember(Color colour) {
        if (colour == null || (RECENT && RECENT[0] == colour)) return
        RECENT.setAll([colour] + RECENT.findAll { it != colour }.take(RECENT_LIMIT - 1))
    }

    static ObservableList<Color> getRecent() { RECENT }

    private void showSwatches() {
        paletteBox.children.setAll(palette.collect { swatch(it) })
        recentBox.children.setAll(RECENT.collect { swatch(it) })
        recentBox.visible = !RECENT.empty
        markSelected()
    }

    private Button swatch(Color colour) {
        def button = new Button()
        button.styleClass.setAll('groovyfx-colour-swatch')
        button.style = "-fx-background-color: ${toHex(colour)};"
        button.accessibleText = toHex(colour)
        button.userData = colour
        button.onAction = {
            setValue(colour)
            remember(getValue())
        }
        button
    }

    private void markSelected() {
        (paletteBox.children + recentBox.children).each {
            it.pseudoClassStateChanged(SELECTED, it.userData == getValue())
        }
    }

    private static Label heading(String text) {
        def label = new Label(text)
        label.styleClass.add('groovyfx-colour-heading')
        label
    }

    private static VBox captioned(String text, TextField field) {
        def label = heading(text)
        label.labelFor = field
        new VBox(2d, label, field)
    }

    Color getValue() { value.get() }
    void setValue(Color colour) { value.set(solidIfNeeded(colour)) }
    ObjectProperty<Color> valueProperty() { value }

    boolean getShowOpacity() { showOpacity.get() }
    void setShowOpacity(boolean show) { showOpacity.set(show) }
    BooleanProperty showOpacityProperty() { showOpacity }

    ObservableList<Color> getPalette() { palette }
    /** Colours, or text such as {@code '#1f77b4'} and {@code 'white'}. */
    void setPalette(Collection colours) { palette.setAll(colours.collect { it instanceof Color ? it : Color.web(it.toString()) }) }
}
