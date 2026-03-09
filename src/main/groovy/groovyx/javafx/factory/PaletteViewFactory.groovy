/*
 * SPDX-License-Identifier: Apache-2.0
 *
 * Copyright 2011-2024 the original author or authors.
 */
package groovyx.javafx.factory

import groovy.util.FactoryBuilderSupport
import groovy.util.AbstractFactory
import groovyx.javafx.components.PaletteView

class PaletteViewFactory extends AbstractFactory {

    @Override
    Object newInstance(FactoryBuilderSupport builder, Object name, Object value, Map attributes) {
        def view = new PaletteView()

        // renderStrategy: "treeView" or "titledPane" (or enum constant)
        if (attributes?.containsKey("renderStrategy")) {
            def rs = attributes.remove("renderStrategy")
            if (rs instanceof PaletteView.RenderStrategy) {
                view.renderStrategy = rs
            } else if (rs?.toString()?.equalsIgnoreCase("titledPane")) {
                view.renderStrategy = PaletteView.RenderStrategy.TITLED_PANE
            } else {
                view.renderStrategy = PaletteView.RenderStrategy.TREE_VIEW
            }
        }
        if (attributes?.containsKey("model")) {
            view.model = attributes.remove("model")
        }
        if (attributes?.containsKey("onItemActivated")) {
            view.onItemActivated = attributes.remove("onItemActivated")
        }
        if (attributes?.containsKey("onItemSelected")) {
            view.onItemSelected = attributes.remove("onItemSelected")
        }
        return view
    }

    @Override
    boolean isLeaf() { true }

    @Override
    void onNodeCompleted(FactoryBuilderSupport builder, Object parent, Object node) {
        // nothing
    }
}
