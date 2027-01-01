/*
 * SPDX-License-Identifier: Apache-2.0
 */
package groovyx.javafx.diagram

import groovy.transform.CompileStatic
import groovy.transform.EqualsAndHashCode
import groovy.transform.ToString
import javafx.scene.paint.Color

/**
 * How one element is drawn, apart from its two main colours: lettering, line, corners and a second colour to fade to.
 *
 * <p>Whatever is null is left to the stylesheet. A look never changes; {@link #change} gives another one.</p>
 *
 * <pre>{@code shape.look = shape.look.change(bold: true, lineWidth: 2, corner: 8) }</pre>
 */
@CompileStatic
@EqualsAndHashCode
@ToString(includeNames = true, ignoreNulls = true)
final class DiagramLook {

    enum LineStyle {
        SOLID([]), DASHED([6d, 4d]), DOTTED([1d, 3d]), DASH_DOT([8d, 3d, 1d, 3d]), LONG_DASH([12d, 5d])

        /** Lengths of the dashes and gaps, for a line one wide. */
        final List<Double> dashes

        LineStyle(List<Double> dashes) { this.dashes = dashes.asImmutable() }

        /** For a line this wide. */
        List<Double> dashesFor(double width) { dashes.collect { Double d -> d * Math.max(1d, width * 0.7d) } }
    }

    /** Corners offered to the user, from square to very round. */
    static final List<Double> CORNERS = [0d, 4d, 8d, 12d, 18d, 26d].asImmutable()
    static final List<Double> WIDTHS = [1d, 2d, 3d, 4d, 5d, 6d].asImmutable()

    static final DiagramLook DEFAULT = new DiagramLook([:])

    final String fontFamily
    /** In points. */
    final Double fontSize
    final Boolean bold
    final Boolean italic
    final Color textColour
    final Double lineWidth
    final LineStyle lineStyle
    /** Radius of the corners. Shapes without corners take no notice. */
    final Double corner
    /** The fill fades to this colour, downwards or else to the right. */
    final Color fadeTo
    final Boolean fadeAcross

    /** From the properties above by name. Colours and the line style may be text, as {@link #toMap} writes them. */
    DiagramLook(Map<String, ?> values) {
        Set<String> odd = values.keySet() - NAMES
        if (odd) throw new IllegalArgumentException("A look has no ${odd.join(', ')}. It has ${NAMES.join(', ')}")
        fontFamily = values.fontFamily ? values.fontFamily.toString() : null
        fontSize = number(values.fontSize, 1, 400)
        bold = values.bold == null ? null : values.bold as Boolean
        italic = values.italic == null ? null : values.italic as Boolean
        textColour = DiagramColors.parse(values.textColour)
        lineWidth = number(values.lineWidth, 0.1, 50)
        Object style = values.lineStyle
        lineStyle = style == null || style instanceof LineStyle ? (LineStyle) style : LineStyle.valueOf(style.toString().toUpperCase(Locale.ROOT))
        corner = number(values.corner, 0, 200)
        fadeTo = DiagramColors.parse(values.fadeTo)
        fadeAcross = values.fadeAcross ? true : null
    }

    static final List<String> NAMES = ['fontFamily', 'fontSize', 'bold', 'italic', 'textColour', 'lineWidth', 'lineStyle',
                                               'corner', 'fadeTo', 'fadeAcross'].asImmutable()

    private static Double number(Object value, double least, double most) {
        value == null ? null : Math.max(least, Math.min(most, (value as Number).doubleValue())) as Double
    }

    /** The same look with these properties changed. Null leaves one to the stylesheet again. */
    DiagramLook change(Map<String, ?> values) { new DiagramLook(all() + values) }

    private Map<String, Object> all() {
        [fontFamily: (Object) fontFamily, fontSize: fontSize, bold: bold, italic: italic, textColour: textColour, lineWidth: lineWidth,
         lineStyle: lineStyle, corner: corner, fadeTo: fadeTo, fadeAcross: fadeAcross]
    }

    boolean isDefault() { all().every { it.value == null } }

    /** Only what is set, as text, numbers and true, ready for JSON. */
    Map<String, Object> toMap() {
        all().findAll { it.value != null }.collectEntries { String name, Object v ->
            [name, v instanceof Color || v instanceof LineStyle ? v.toString() : v]
        } as Map<String, Object>
    }

    /** The lettering as CSS, which everything inside inherits. */
    Map<String, Object> textStyle() {
        ['-fx-font-family': fontFamily == null ? null : "'${fontFamily.replaceAll(/['"\\;{}]/, '')}'".toString(),
         '-fx-font-size'  : fontSize == null ? null : fontSize + 'pt',
         '-fx-font-weight': bold == null ? null : bold ? 'bold' : 'normal',
         '-fx-font-style' : italic == null ? null : italic ? 'italic' : 'normal'] as Map<String, Object>
    }

    /** The fill as CSS when it fades, or null when it is plain. */
    String paint(Color fill) {
        fadeTo == null ? null : "linear-gradient(to ${fadeAcross ? 'right' : 'bottom'}, ${fill == null ? '-diagram-fill' : DiagramColors.css(fill)}, ${DiagramColors.css(fadeTo)})"
    }
}
