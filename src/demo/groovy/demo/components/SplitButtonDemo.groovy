package demo.components

import groovyx.javafx.GroovyFX
import groovyx.javafx.SceneGraphBuilder

GroovyFX.start {
    SceneGraphBuilder sgb = delegate as SceneGraphBuilder
    sgb.with {
        stage(title: 'SplitButton Demo', width: 400, height: 250, visible: true) {
            scene {
                vbox(spacing: 20, style: '-fx-padding: 30;') {
                    label(text: 'SplitButton — primary action + dropdown',
                          style: '-fx-font-size: 14; -fx-font-weight: bold;')

                    splitButton('Save', onAction: { println 'Primary: Save' }) {
                        menuItem('Save As...', onAction: { println 'Save As' })
                        menuItem('Save Copy',  onAction: { println 'Save Copy' })
                        menuItem('Export PDF', onAction: { println 'Export PDF' })
                    }

                    splitButton('Share', onAction: { println 'Primary: Share' }) {
                        menuItem('Share via Email',  onAction: { println 'Email' })
                        menuItem('Share via Slack',  onAction: { println 'Slack' })
                        menuItem('Copy Link',        onAction: { println 'Copy Link' })
                    }
                }
            }
        }
    }
}
