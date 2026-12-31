package demo.components

import groovyx.javafx.GroovyFX
import groovyx.javafx.SceneGraphBuilder
import groovyx.javafx.appsupport.Theme

/** The default look of the components, in light and dark. Neither needs a stylesheet from the application. */
GroovyFX.start {
    SceneGraphBuilder sgb = delegate as SceneGraphBuilder
    sgb.with {
        stage(title: 'Theme Demo', width: 760, height: 620, visible: true) {
            scene(id: 'demoScene') {
                vbox(spacing: 14, padding: 16) {
                    hbox(spacing: 10, alignment: 'CENTER_LEFT') {
                        label('Dark')
                        toggleSwitch(id: 'dark')
                        button('Go dark', onAction: { dark.selected = !dark.selected })
                        button('Default button', defaultButton: true)
                    }
                    breadcrumb {
                        crumb('Home')
                        crumb('Library')
                        crumb('Theme')
                    }
                    hbox(spacing: 8) {
                        badge('Default')
                        badge('New', variant: 'primary')
                        badge('OK', variant: 'success')
                        badge('Check', variant: 'warning')
                        badge('Hot', variant: 'danger')
                    }
                    card {
                        cardHeader { label('A card', style: '-fx-font-weight: bold;') }
                        cardBody {
                            formLayout {
                                field(label: 'Name', validate: { it ? null : 'Please give a name' }) { textField() }
                                field(label: 'Amount') { numberField(12.5, max: 10) }
                                field(label: 'Tags') { tagInput(id: 'tags') }
                            }
                        }
                    }
                    stepper(id: 'steps', prefHeight: 170) {
                        step(label: 'Choose') { label('First step') }
                        step(label: 'Confirm') { label('Second step') }
                        step(label: 'Finish') { label('Last step') }
                    }
                }
            }
        }
        ['groovy', 'javafx'].each { tags.addTag(it) }
        steps.currentIndex = 1
        dark.selectedProperty().addListener { obs, old, now -> Theme.setDark(demoScene, now) }
    }
}
