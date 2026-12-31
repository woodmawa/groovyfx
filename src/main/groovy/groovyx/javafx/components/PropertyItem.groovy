/*
 * SPDX-License-Identifier: Apache-2.0
 */
package groovyx.javafx.components

import javafx.beans.value.ObservableValue
import javafx.scene.paint.Color

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/**
 * One line of a {@link PropertySheet}: what it is called, how it is edited, and where it is kept.
 */
class PropertyItem {

    /** What the user sees. */
    String name

    /** The property of the sheet's target that this edits. Not needed with {@code read} and {@code write}. */
    String property

    /** Heading to put it under. */
    String category

    /** Shown at the bottom of the sheet while the property is in use. */
    String description

    /** Decides the editor. Worked out from the target when not given. */
    Class type

    /** Values to choose from. */
    Collection options

    boolean editable = true

    /** Given the new value, returns a message when it can't be accepted. */
    Closure validate

    /** Instead of {@code property}: given the target, returns the value. */
    Closure read

    /** Instead of {@code property}: given the target and the new value, stores it. */
    Closure write

    String getName() { name ?: humanise(property) }

    Object valueIn(Object target) { read ? read.call(target) : target[property] }

    void store(Object target, Object value) {
        if (write) write.call(target, value)
        else target[property] = value
    }

    boolean isWritable() { editable && (write || !read) }

    Class typeIn(Object target) {
        if (type) return type
        def declared = target instanceof Map || !property ? null : target.metaClass.getMetaProperty(property)?.type
        if (declared && declared != Object) return declared
        valueIn(target)?.getClass() ?: String
    }

    /** The JavaFX property behind it, when the target has one, so the sheet can follow it. */
    ObservableValue observableIn(Object target) {
        if (!property || target instanceof Map) return null
        def accessor = "${property}Property".toString()
        target.metaClass.respondsTo(target, accessor) ? target."$accessor"() as ObservableValue : null
    }

    /** An item for each property of a bean or map that can be written and has an editor. */
    static List<PropertyItem> describe(Object target) {
        if (target instanceof Map) return target.keySet().collect { new PropertyItem(property: it.toString()) }
        target.metaClass.properties.findAll { property ->
            property instanceof MetaBeanProperty && property.setter && property.getter &&
                    property.setter.public && !property.setter.static && hasEditor(property.type)
        }.collect { new PropertyItem(property: it.name) }.sort { it.getName() }
    }

    static boolean hasEditor(Class type) {
        type in [String, Boolean, boolean, Color, LocalDate, LocalTime, LocalDateTime] || type.enum || isNumber(type)
    }

    static boolean isNumber(Class type) {
        Number.isAssignableFrom(type) || type in [int, long, double, float, short, byte]
    }

    private static String humanise(String property) {
        property ? property.replaceAll(/([a-z0-9])([A-Z])/) { all, a, b -> "$a ${b.toLowerCase()}" }.capitalize() : null
    }
}
