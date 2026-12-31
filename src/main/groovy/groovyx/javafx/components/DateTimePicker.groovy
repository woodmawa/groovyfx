/*
 * SPDX-License-Identifier: Apache-2.0
 */
package groovyx.javafx.components

import javafx.beans.property.ObjectProperty
import javafx.beans.property.SimpleObjectProperty
import javafx.collections.SetChangeListener
import javafx.css.PseudoClass
import javafx.scene.AccessibleRole
import javafx.scene.control.DateCell
import javafx.scene.control.DatePicker
import javafx.scene.layout.HBox
import javafx.util.Callback

import java.time.LocalDate
import java.time.LocalDateTime

/**
 * A date picker and a {@link TimePicker} side by side, with one {@link LocalDateTime} value.
 *
 * <pre>{@code dateTimePicker(value: LocalDateTime.now(), min: '2027-01-01T09:00', minuteStep: 15)}</pre>
 *
 * <p>The value is null until both halves are filled in. Days outside {@code min} and {@code max}
 * cannot be picked, and on the first and last day neither can the times. A value outside the
 * range, or a time that can't be read, sets the {@code :invalid} pseudo-class.</p>
 *
 * <p>Style class: {@code groovyfx-date-time-picker}</p>
 */
class DateTimePicker extends HBox {

    static final PseudoClass INVALID = PseudoClass.getPseudoClass('invalid')

    final DatePicker datePicker = new DatePicker()
    final TimePicker timePicker = new TimePicker()

    private final ObjectProperty<LocalDateTime> value = new SimpleObjectProperty<>(this, 'value')
    private final ObjectProperty<LocalDateTime> min = new SimpleObjectProperty<>(this, 'min')
    private final ObjectProperty<LocalDateTime> max = new SimpleObjectProperty<>(this, 'max')
    private boolean updating

    DateTimePicker() {
        super(6d)
        styleClass.add('groovyfx-date-time-picker')
        setAccessibleRole(AccessibleRole.PARENT)
        datePicker.prefWidth = 130
        children.addAll(datePicker, timePicker)

        datePicker.valueProperty().addListener { o, before, now -> join() }
        timePicker.valueProperty().addListener { o, before, now -> join() }
        value.addListener { o, before, now -> split(now as LocalDateTime) }
        [min, max].each { it.addListener { o, before, now -> limit() } }
        timePicker.pseudoClassStates.addListener({ SetChangeListener.Change c -> validate() } as SetChangeListener)
        limit()
    }

    private void join() {
        limit()
        if (updating) return
        updating = true
        try {
            def date = datePicker.value, time = timePicker.value
            value.set(date && time != null ? LocalDateTime.of(date, time) : null)
        } finally {
            updating = false
        }
        validate()
    }

    private void split(LocalDateTime now) {
        if (updating) return
        updating = true
        try {
            datePicker.value = now?.toLocalDate()
            timePicker.value = now?.toLocalTime()
        } finally {
            updating = false
        }
        validate()
    }

    private void limit() {
        def date = datePicker.value
        def first = getMin(), last = getMax()
        timePicker.min = date && date == first?.toLocalDate() ? first.toLocalTime() : null
        timePicker.max = date && date == last?.toLocalDate() ? last.toLocalTime() : null
        datePicker.dayCellFactory = { new LimitedDay(first: first?.toLocalDate(), last: last?.toLocalDate()) } as Callback
        validate()
    }

    private void validate() {
        def now = getValue()
        boolean outside = now != null && ((getMin() && now.isBefore(getMin())) || (getMax() && now.isAfter(getMax())))
        pseudoClassStateChanged(INVALID, outside || timePicker.pseudoClassStates.contains(INVALID))
    }

    LocalDateTime getValue() { value.get() }
    void setValue(LocalDateTime dateTime) { value.set(dateTime) }
    ObjectProperty<LocalDateTime> valueProperty() { value }

    LocalDateTime getMin() { min.get() }
    void setMin(LocalDateTime dateTime) { min.set(dateTime) }
    ObjectProperty<LocalDateTime> minProperty() { min }

    LocalDateTime getMax() { max.get() }
    void setMax(LocalDateTime dateTime) { max.set(dateTime) }
    ObjectProperty<LocalDateTime> maxProperty() { max }

    private static class LimitedDay extends DateCell {
        LocalDate first, last

        @Override
        void updateItem(LocalDate day, boolean empty) {
            super.updateItem(day, empty)
            if (!empty && ((first && day.isBefore(first)) || (last && day.isAfter(last)))) setDisable(true)
        }
    }
}
