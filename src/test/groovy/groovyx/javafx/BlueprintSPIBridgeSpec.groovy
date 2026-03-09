/*
 * SPDX-License-Identifier: Apache-2.0
 *
 * Copyright 2011-2024 the original author or authors.
 */
package groovyx.javafx

import groovyx.javafx.SceneGraphBuilder
import spock.lang.Specification

class BlueprintSPIBridgeSpec extends Specification {

    def "buildBlueprintTypeIndex includes static fallback types"() {
        given:
        def builder = new SceneGraphBuilder(false)
        when:
        def index = builder.buildBlueprintTypeIndex()
        then:
        index.containsKey('vbox')
        index.containsKey('hbox')
        index.containsKey('button')
        index.containsKey('label')
        index.containsKey('textField')
        index.containsKey('tableView')
    }

    def "buildBlueprintTypeIndex returns non-empty map"() {
        given: def builder = new SceneGraphBuilder(false)
        when: def index = builder.buildBlueprintTypeIndex()
        then: index.size() >= 20
    }

    def "blueprintStatic method creates BlueprintModule without FX runtime"() {
        when:
        def bpm = SceneGraphBuilder.blueprintStatic {
            vbox {
                label()
            }
        }
        then:
        bpm != null
        bpm.blueprint != null
    }
}
