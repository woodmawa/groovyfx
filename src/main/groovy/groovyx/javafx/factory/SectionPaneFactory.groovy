/*
 * SPDX-License-Identifier: Apache-2.0
 */
package groovyx.javafx.factory

import groovyx.javafx.components.SectionPane
import javafx.scene.Node

/** {@code sectionPane { vbox(sectionTitle: 'General') { ... } }}. Each child is a section. */
class SectionPaneFactory extends AbstractNodeFactory {

    private static final String TITLE = 'groovyfx-section-title'

    SectionPaneFactory() { super(SectionPane) }

    @Override
    Object newInstance(FactoryBuilderSupport builder, Object name, Object value, Map attributes) { new SectionPane() }

    @Override
    void onFactoryRegistration(FactoryBuilderSupport builder, String registeredName, String group) {
        builder.addAttributeDelegate { b, node, attributes ->
            def title = attributes.remove('sectionTitle')
            if (title != null && node instanceof Node) node.properties[TITLE] = title.toString()
        }
    }

    @Override
    void setChild(FactoryBuilderSupport builder, Object parent, Object child) {
        if (!(child instanceof Node)) return
        def title = child.properties[TITLE]
        if (!title) throw new IllegalArgumentException('Each child of a sectionPane needs a sectionTitle')
        parent.addSection(title, child)
    }
}
