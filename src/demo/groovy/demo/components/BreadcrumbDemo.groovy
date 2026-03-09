package demo.components

import groovyx.javafx.GroovyFX
import groovyx.javafx.SceneGraphBuilder

GroovyFX.start {
    SceneGraphBuilder sgb = delegate as SceneGraphBuilder
    sgb.with {
        stage(title: 'Breadcrumb Demo', width: 500, height: 250, visible: true) {
            scene {
                vbox(spacing: 20, style: '-fx-padding: 24;') {
                    label(text: 'Breadcrumb navigation',
                          style: '-fx-font-size: 14; -fx-font-weight: bold;')

                    breadcrumb {
                        crumb('Home',     onAction: { println 'Navigate: Home' })
                        crumb('Products', onAction: { println 'Navigate: Products' })
                        crumb('Category', onAction: { println 'Navigate: Category' })
                        crumb('Detail')
                    }

                    label(text: 'With custom separator:')

                    breadcrumb(separator: ' > ') {
                        crumb('Dashboard', onAction: { println 'Dashboard' })
                        crumb('Reports',   onAction: { println 'Reports' })
                        crumb('Q1 2025')
                    }
                }
            }
        }
    }
}
