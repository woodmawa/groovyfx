/*
 * SPDX-License-Identifier: Apache-2.0
 */
package groovyx.javafx.components

import javafx.beans.property.IntegerProperty
import javafx.beans.property.ObjectProperty
import javafx.beans.property.SimpleIntegerProperty
import javafx.beans.property.SimpleObjectProperty
import javafx.css.PseudoClass
import javafx.scene.control.ComboBox
import javafx.util.StringConverter

import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeFormatterBuilder
import java.time.format.DateTimeParseException
import java.time.format.FormatStyle

/**
 * Picks a time of day, from a list or by typing.
 *
 * <pre>{@code timePicker(value: '09:30', min: '08:00', max: '18:00', minuteStep: 15)}</pre>
 *
 * <p>The list goes from {@code min} to {@code max} in steps of {@code minuteStep}. Any time between
 * can be typed: 9:30, 930, 9 and 9:30 pm are all understood. Times are shown the way the
 * {@code locale} does; {@code hour24} overrides that. Text that is no time, or outside the range,
 * sets the {@code :invalid} pseudo-class and leaves the value as it was.</p>
 *
 * <p>Style class: {@code groovyfx-time-picker}</p>
 */
class TimePicker extends ComboBox<LocalTime> {

    static final PseudoClass INVALID = PseudoClass.getPseudoClass('invalid')

    private static final List<String> TYPED = ['H:mm', 'H:mm:ss', 'H', 'Hmm', 'h:mm a', 'h:mma', 'h a', 'ha']

    private final ObjectProperty<LocalTime> min = new SimpleObjectProperty<>(this, 'min')
    private final ObjectProperty<LocalTime> max = new SimpleObjectProperty<>(this, 'max')
    private final IntegerProperty minuteStep = new SimpleIntegerProperty(this, 'minuteStep', 30)
    private Locale locale = Locale.getDefault(Locale.Category.FORMAT)
    private Boolean hour24
    private DateTimeFormatter shown

    // Setters and getters throughout: ComboBox has private fields called value, items and converter
    TimePicker() {
        styleClass.add('groovyfx-time-picker')
        setEditable(true)
        setPrefWidth(110)
        setVisibleRowCount(8)
        chooseFormat()
        [min, max, minuteStep].each { it.addListener { o, before, now -> fillList() } }
        fillList()
        getEditor().textProperty().addListener { o, before, now -> validate(now as String) }
    }

    /** The time the text stands for, or null when it isn't one. */
    LocalTime parse(String text) {
        def typed = plainSpaces(text ?: '').trim()
        if (!typed) return null
        for (formatter in [shown] + TYPED.collect { lenient(it) }) {
            try {
                return LocalTime.parse(typed, formatter)
            } catch (DateTimeParseException ignored) {
                // try the next form
            }
        }
        null
    }

    String format(LocalTime time) { time == null ? '' : plainSpaces(shown.format(time)) }

    boolean isInRange(LocalTime time) {
        (getMin() == null || !time.isBefore(getMin())) && (getMax() == null || !time.isAfter(getMax()))
    }

    private void validate(String text) {
        def time = parse(text)
        pseudoClassStateChanged(INVALID, text?.trim() && (time == null || !isInRange(time)))
    }

    /** Java puts a narrow no-break space before AM and PM, which nobody can type. */
    private static String plainSpaces(String text) { text.replace('\u202f', ' ').replace('\u00a0', ' ') }

    private static DateTimeFormatter lenient(String pattern) {
        new DateTimeFormatterBuilder().parseCaseInsensitive().appendPattern(pattern).toFormatter(Locale.ENGLISH)
    }

    private void chooseFormat() {
        shown = hour24 == null ? DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(locale)
                : DateTimeFormatter.ofPattern(hour24 ? 'HH:mm' : 'h:mm a', locale)
        def picker = this
        // a new converter makes the control show its value again
        setConverter(new StringConverter<LocalTime>() {
            String toString(LocalTime time) { picker.format(time) }

            LocalTime fromString(String text) {
                if (!text?.trim()) return null
                def time = picker.parse(text)
                time != null && picker.isInRange(time) ? time : picker.getValue()
            }
        })
    }

    private void fillList() {
        int first = (getMin() ?: LocalTime.MIN).toSecondOfDay().intdiv(60)
        int last = (getMax() ?: LocalTime.MAX).toSecondOfDay().intdiv(60)
        def times = []
        for (int minute = first; minute <= last; minute += getMinuteStep()) times << LocalTime.ofSecondOfDay(minute * 60L)
        def kept = getValue()
        getItems().setAll(times)
        setValue(kept)
        validate(getEditor().text)
    }

    LocalTime getMin() { min.get() }
    void setMin(LocalTime time) { min.set(time) }
    ObjectProperty<LocalTime> minProperty() { min }

    LocalTime getMax() { max.get() }
    void setMax(LocalTime time) { max.set(time) }
    ObjectProperty<LocalTime> maxProperty() { max }

    int getMinuteStep() { minuteStep.get() }
    void setMinuteStep(int minutes) {
        if (minutes < 1) throw new IllegalArgumentException("minuteStep must be at least 1, not $minutes")
        minuteStep.set(minutes)
    }
    IntegerProperty minuteStepProperty() { minuteStep }

    Locale getLocale() { locale }
    void setLocale(Locale locale) {
        this.locale = locale
        chooseFormat()
    }

    /** True for 17:30, false for 5:30 PM, null for whatever the locale does. */
    Boolean getHour24() { hour24 }
    void setHour24(Boolean hour24) {
        this.hour24 = hour24
        chooseFormat()
    }
}
