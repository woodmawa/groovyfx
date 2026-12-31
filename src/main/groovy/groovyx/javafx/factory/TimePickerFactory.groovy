/*
 * SPDX-License-Identifier: Apache-2.0
 */
package groovyx.javafx.factory

import groovyx.javafx.components.DateTimePicker
import groovyx.javafx.components.TimePicker

import java.time.LocalDateTime
import java.time.LocalTime

/**
 * {@code timePicker(value:, min:, max:, minuteStep:, locale:, hour24:)} and {@code dateTimePicker(...)}
 * with the same attributes. Times may be given as text, such as {@code '09:30'} or
 * {@code '2027-01-31T09:30'}.
 */
class TimePickerFactory extends AbstractNodeFactory {

    TimePickerFactory(Class beanClass) { super(beanClass) }

    @Override
    Object newInstance(FactoryBuilderSupport builder, Object name, Object value, Map attributes) {
        def picker = beanClass.getDeclaredConstructor().newInstance()
        TimePicker times = picker instanceof DateTimePicker ? picker.timePicker : picker
        ['locale', 'hour24', 'minuteStep'].each {
            if (attributes.containsKey(it)) times[it] = attributes.remove(it)
        }
        // the range first, so that the value is checked against it
        ['min', 'max'].each {
            if (attributes.containsKey(it)) picker[it] = read(attributes.remove(it))
        }
        def start = attributes.containsKey('value') ? attributes.remove('value') : value
        if (start != null) picker.setValue(read(start))
        picker
    }

    private Object read(Object time) {
        if (!(time instanceof CharSequence)) return time
        beanClass == DateTimePicker ? LocalDateTime.parse(time) : LocalTime.parse(time)
    }

    @Override
    boolean isLeaf() { true }
}
