package demo.components

import groovyx.javafx.GroovyFX
import javafx.scene.paint.Color

/** A properties view in sections: a form, a table edited in place, colours, and formatted text. */
GroovyFX.start {
    def team = [[name: 'Ada', role: 'Admin', active: true], [name: 'Linus', role: 'User', active: true], [name: 'Grace', role: 'User', active: false]]

    stage(title: 'Properties View Demo', width: 760, height: 420, visible: true) {
        scene {
            borderPane {
                center {
                    sectionPane(id: 'sections') {
                        borderPane(sectionTitle: 'People') {
                            center {
                                editTable(id: 'people') {
                                    textColumn('Name', read: { it.name }, write: { person, text ->
                                        if (!text.trim()) throw new IllegalArgumentException('A name is needed')
                                        person.name = text
                                    })
                                    choiceColumn('Role', options: ['User', 'Admin'], read: { it.role }, write: { person, role -> person.role = role })
                                    checkColumn('Active', read: { it.active }, write: { person, on -> person.active = on })
                                }
                            }
                        }
                        vbox(sectionTitle: 'Colours', spacing: 10, padding: 12) {
                            colorButton(icon: 'fill', title: 'Fill colour', onSelect: { sample.fill = it ?: Color.LIGHTGRAY })
                            rectangle(id: 'sample', width: 200, height: 100, fill: Color.LIGHTGRAY, stroke: Color.GRAY)
                            colorSelector(onSelect: { sample.fill = it ?: Color.LIGHTGRAY })
                        }
                        richTextEditor(sectionTitle: 'Notes', html: '<h3>Team notes</h3><p>Meet on <b>Tuesday</b>.</p>')
                    }
                }
                bottom { label(id: 'status', text: ' ', padding: 6) }
            }
        }
    }
    people.rows = team
    people.onProblem = { status.text = it }
}
