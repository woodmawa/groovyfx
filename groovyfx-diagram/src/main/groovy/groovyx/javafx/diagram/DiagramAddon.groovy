/*
 * SPDX-License-Identifier: Apache-2.0
 */
package groovyx.javafx.diagram

import groovyx.javafx.SceneGraphBuilder
import groovyx.javafx.spi.SceneGraphAddon
import javafx.geometry.Point2D
import javafx.scene.Node

/** Adds the diagram words to the GroovyFX builder. Found by itself when the module is on the classpath. */
class DiagramAddon implements SceneGraphAddon {

    @Override
    void apply(SceneGraphBuilder builder) {
        builder.register('diagramSurface', new SurfaceFactory())
        builder.register('diagramShape', new ShapeFactory(DiagramShape))
        builder.register('diagramFrame', new ShapeFactory(DiagramFrame))
        builder.register('diagramNote', new ShapeFactory(DiagramNote))
        builder.register('diagramConnector', new ConnectorFactory())
        builder.register('connectorLabel', new LabelFactory())
    }

    private static class SurfaceFactory extends AbstractFactory {
        // Connectors wait here until every shape they might name has been added
        private final Map<DiagramSurface, List<DiagramConnector>> waiting = new IdentityHashMap<>()

        @Override
        Object newInstance(FactoryBuilderSupport builder, Object name, Object value, Map attributes) {
            def surface = new DiagramSurface()
            waiting[surface] = []
            surface
        }

        @Override
        void setChild(FactoryBuilderSupport builder, Object parent, Object child) {
            if (child instanceof DiagramShape) parent.load(child)
            else if (child instanceof DiagramConnector) waiting[parent] << child
            else throw new IllegalArgumentException("A diagramSurface holds diagram shapes, frames and connectors, not ${child.class.simpleName}")
        }

        @Override
        void onNodeCompleted(FactoryBuilderSupport builder, Object parent, Object node) {
            waiting.remove(node).each { DiagramConnector c ->
                def ends = c.properties.remove(ENDS)
                c.source = shape(node, ends.from)
                c.target = shape(node, ends.to)
                node.load(c)
            }
        }

        private static DiagramShape shape(DiagramSurface surface, Object end) {
            def found = end instanceof DiagramShape ? end : surface.find(end?.toString())
            if (found instanceof DiagramShape) return found
            throw new IllegalArgumentException("A diagramConnector needs from and to: a shape or its id, not '$end'")
        }
    }

    private static final Object ENDS = new Object()

    private static class ShapeFactory extends AbstractFactory {
        private final Class<? extends DiagramShape> type

        ShapeFactory(Class<? extends DiagramShape> type) { this.type = type }

        @Override
        Object newInstance(FactoryBuilderSupport builder, Object name, Object value, Map attributes) {
            def shape = type.getDeclaredConstructor().newInstance()
            shape.id = attributes.id       // the builder only makes a variable of it
            if (value != null && shape instanceof DiagramFrame) shape.title = value.toString()
            if (value != null && shape instanceof DiagramNote) shape.text = value.toString()
            def number = { String key, double otherwise -> attributes.containsKey(key) ? attributes.remove(key) as double : otherwise }
            shape.geometry = new ShapeGeometry(number('x', 0d), number('y', 0d), number('width', -1d), number('height', -1d))
            if (attributes.outline != null) shape.outline = DiagramShape.Outline.valueOf(attributes.remove('outline').toString().toUpperCase())
            if (attributes.fill != null) shape.fill = DiagramColors.parse(attributes.remove('fill'))
            if (attributes.stroke != null) shape.stroke = DiagramColors.parse(attributes.remove('stroke'))
            if (attributes.look != null) shape.look = new DiagramLook(attributes.remove('look'))
            shape
        }

        @Override
        void setChild(FactoryBuilderSupport builder, Object parent, Object child) {
            if (child instanceof Node) parent.children.add(child)
        }
    }

    private static class ConnectorFactory extends AbstractFactory {
        @Override
        Object newInstance(FactoryBuilderSupport builder, Object name, Object value, Map attributes) {
            def connector = new DiagramConnector()
            connector.id = attributes.id
            connector.properties[ENDS] = [from: attributes.remove('from'), to: attributes.remove('to')]
            if (value != null) connector.addLabel(value.toString())
            if (attributes.routing != null) connector.routing = DiagramConnector.Routing.valueOf(attributes.remove('routing').toString().toUpperCase())
            ['sourceMark', 'targetMark'].each { key ->
                if (attributes[key] != null) connector[key] = DiagramConnector.Mark.valueOf(attributes.remove(key).toString().toUpperCase())
            }
            if (attributes.stroke != null) connector.stroke = DiagramColors.parse(attributes.remove('stroke'))
            if (attributes.look != null) connector.look = new DiagramLook(attributes.remove('look'))
            if (attributes.bends != null) connector.bends = attributes.remove('bends').collect { new Point2D(it[0], it[1]) }
            connector
        }

        @Override
        void setChild(FactoryBuilderSupport builder, Object parent, Object child) {
            if (child instanceof ConnectorLabel) parent.addLabel(child)
        }
    }

    private static class LabelFactory extends AbstractFactory {
        @Override boolean isLeaf() { true }

        @Override
        Object newInstance(FactoryBuilderSupport builder, Object name, Object value, Map attributes) {
            value == null ? new ConnectorLabel() : new ConnectorLabel(value.toString())
        }
    }
}
