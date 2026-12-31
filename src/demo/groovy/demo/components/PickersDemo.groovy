package demo.components

import groovyx.javafx.GroovyFX

/** Time, date and time, and colour. */
GroovyFX.start {
    stage(title: 'Pickers Demo', width: 640, height: 480, visible: true) {
        scene {
            hbox(spacing: 24, padding: 16) {
                    formLayout {
                        field(label: 'Opens') { timePicker(id: 'opens', value: '09:00', min: '08:00', max: '18:00', minuteStep: 15) }
                        field(label: 'US style') { timePicker(value: '17:30', locale: Locale.US) }
                        field(label: 'Out of range') { timePicker(value: '20:00', max: '18:00') }
                        field(label: 'Meeting') { dateTimePicker(id: 'meeting', value: '2027-01-31T14:00', min: '2027-01-10T09:00') }
                        field(label: 'Line colour') { colorField(id: 'line', value: 'steelblue') }
                        field(label: 'Solid only') { colorField(value: 'tomato', showOpacity: false) }
                    }
                vbox(spacing: 16) {
                    colorPanel(id: 'panel', value: '#2E8B57C0')
                    rectangle(width: 200, height: 60, fill: bind(panel.valueProperty()), stroke: bind(line.valueProperty()), strokeWidth: 6)
                }
            }
        }
    }
}
