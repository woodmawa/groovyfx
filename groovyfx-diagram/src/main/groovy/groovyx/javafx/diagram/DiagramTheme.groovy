/*
 * SPDX-License-Identifier: Apache-2.0
 */
package groovyx.javafx.diagram

import groovy.transform.CompileStatic
import groovy.transform.EqualsAndHashCode
import javafx.scene.paint.Color

/**
 * How each kind of element is drawn, under one name. The application decides what the kinds are.
 *
 * <pre>{@code
 * def theme = new DiagramTheme('Warm', [step: DiagramTheme.part(fill: '#fff3b0', stroke: '#8f7d1e'), flow: DiagramTheme.part(stroke: '#8f7d1e')])
 * theme.apply(shape, 'decision', 'step')      // as a decision, or as a step when the theme says nothing of decisions
 * }</pre>
 *
 * <p>It only changes what it is applied to, and that keeps its look when the theme changes. {@link #toMap} gives plain
 * values for JSON. A theme never changes.</p>
 */
@CompileStatic
@EqualsAndHashCode(includes = ['name', 'parts'])
final class DiagramTheme {

    /** The look of one kind. Null leaves a colour to the stylesheet. */
    @EqualsAndHashCode
    static final class Part {
        final Color fill, stroke
        final DiagramLook look
        Part(Color fill, Color stroke, DiagramLook look) { this.fill = fill; this.stroke = stroke; this.look = look ?: DiagramLook.DEFAULT }
        boolean isDefault() { fill == null && stroke == null && look.default }
    }

    /** Everything as the stylesheet has it. */
    static final DiagramTheme PLAIN = new DiagramTheme('Default', [:])

    final String name
    final Map<String, Part> parts

    DiagramTheme(String name, Map<String, Part> parts) {
        this.name = name
        this.parts = parts.findAll { !it.value.default }.asImmutable()
    }

    /** From {@code fill}, {@code stroke} and the properties of a {@link DiagramLook}. */
    static Part part(Map<String, ?> values) {
        Map<String, Object> look = values.findAll { it.value != null && it.key in DiagramLook.NAMES } as Map<String, Object>
        new Part(DiagramColors.parse(values.fill), DiagramColors.parse(values.stroke), look ? new DiagramLook(look) : DiagramLook.DEFAULT)
    }

    /** How an element looks now. */
    static Part partOf(DiagramElement e) { new Part(e instanceof DiagramShape ? ((DiagramShape) e).fill : null, e.stroke, e.look) }

    /** The first of these kinds that the theme says something about, or null. */
    Part partFor(String... kinds) {
        for (String k : kinds) if (parts.containsKey(k)) return parts[k]
        null
    }

    /** Give an element the look of the first of these kinds that the theme has. Its look so far goes. */
    void apply(DiagramElement e, String... kinds) {
        Part p = partFor(kinds)
        if (e instanceof DiagramShape) ((DiagramShape) e).fill = p?.fill
        e.stroke = p?.stroke
        e.look = p?.look
    }

    DiagramTheme named(String other) { new DiagramTheme(other, parts) }

    Map<String, Object> toMap() {
        [name: (Object) name, parts: parts.collectEntries { String k, Part p ->
            [k, ([fill: p.fill?.toString(), stroke: p.stroke?.toString()] as Map<String, Object>).findAll { it.value != null } + p.look.toMap()]
        }] as Map<String, Object>
    }

    static DiagramTheme of(Map<String, ?> saved) {
        new DiagramTheme((saved.name ?: 'Theme').toString(), ((Map<String, Map<String, Object>>) (saved.parts ?: [:])).collectEntries { String k, Map<String, Object> v ->
            [k, part(v)]
        } as Map<String, Part>)
    }

    @Override String toString() { name }
}
