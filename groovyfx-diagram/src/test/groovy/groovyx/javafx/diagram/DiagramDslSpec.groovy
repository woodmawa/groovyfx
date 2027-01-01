/*
 * SPDX-License-Identifier: Apache-2.0
 */
package groovyx.javafx.diagram

import groovyx.javafx.SceneGraphBuilder

class DiagramDslSpec extends DiagramSpec {

    def "a diagram is built with the GroovyFX builder"() {
        when:
        def made = fx {
            new SceneGraphBuilder().build {
                diagramSurface(showGrid: true) {
                    diagramConnector('uses', from: 'shop', to: 'bank', targetMark: 'arrow', dashed: true, routing: 'orthogonal') {
                        connectorLabel('1', position: 0.9)
                    }
                    diagramShape(id: 'shop', x: 10, y: 20, width: 120, height: 50) { label('Shop') }
                    diagramShape(id: 'bank', x: 300, y: 20, outline: 'ellipse') { label('Bank') }
                    diagramNote('Cards only', id: 'note', x: 10, y: 300)
                    diagramFrame('alt', id: 'frame', x: 0, y: 0, width: 500, height: 200)
                }
            }
        }
        def line = made.connectors[0]
        then:
        made.shapes*.id == ['shop', 'bank', 'note', 'frame']
        at(made.find('shop')) == [10, 20, 120, 50]
        made.find('frame').title == 'alt'
        made.find('note').text == 'Cards only'
        [line.source.id, line.target.id, line.dashed] == ['shop', 'bank', true]
        line.labels*.text == ['uses', '1']
        line.labels[1].position == 0.9d
        !made.undoManager.canUndo
    }

    def "a connector to something that isn't there says so"() {
        when: fx { new SceneGraphBuilder().build { diagramSurface { diagramConnector(from: 'a', to: 'b') } } }
        then:
        def e = thrown(Exception)
        e.message.contains('diagramConnector') || e.cause?.message?.contains('diagramConnector')
    }
}
