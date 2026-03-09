/*
 * SPDX-License-Identifier: Apache-2.0
 *
 * Copyright 2011-2021 the original author or authors.
 *
 * Licensed under the Apache License, Version 2.0 (the "License")
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package groovyx.javafx.builder

import groovy.lang.DelegatesTo
import groovyx.javafx.module.CachedModule
import groovyx.javafx.module.ModuleRegistry
import groovyx.javafx.module.UIModule
import groovyx.javafx.module.blueprint.BlueprintModule
import groovyx.javafx.module.blueprint.BlueprintRecordingBuilder
import javafx.scene.Node
import javafx.scene.control.*
import javafx.scene.layout.*
import javafx.scene.Group

/**
 * Trait providing Blueprint/UIModule DSL support for SceneGraphBuilder.
 */
trait BlueprintSupport {

    // Provided by FactoryBuilderSupport — used for factory introspection
    abstract Map getRegisteredFactories()

    UIModule compile(@DelegatesTo(strategy = Closure.DELEGATE_FIRST) Closure<?> dsl) {
        new CachedModule(dsl)
    }

    UIModule module(
            String name,
            @DelegatesTo(strategy = Closure.DELEGATE_FIRST) Closure<?> dsl
    ) {
        def m = compile(dsl)
        ModuleRegistry.register(name, m)
        return m
    }

    /**
     * Instance blueprint() — builds the type index dynamically from all registered factories,
     * so SPI-registered components are visible to the Blueprint system.
     */
    BlueprintModule blueprint(@DelegatesTo(value = BlueprintRecordingBuilder, strategy = Closure.DELEGATE_FIRST) Closure cl) {
        Map<String, Class<? extends Node>> typeIndex = buildBlueprintTypeIndex()
        def b = new BlueprintRecordingBuilder(typeIndex)
        def bp = b.build(cl)
        return new BlueprintModule(blueprint: bp)
    }

    /**
     * Static blueprint() — backward-compatible entry point for GroovyFX.blueprint { }
     * uses the static fallback type index only.
     */
    static BlueprintModule blueprintStatic(@DelegatesTo(value = BlueprintRecordingBuilder, strategy = Closure.DELEGATE_FIRST) Closure cl) {
        Map<String, Class<? extends Node>> typeIndex = defaultBlueprintTypeIndex()
        def b = new BlueprintRecordingBuilder(typeIndex)
        def bp = b.build(cl)
        return new BlueprintModule(blueprint: bp)
    }

    /**
     * Builds a type index by merging the static fallback map with any factories
     * registered on this builder (including SPI addons) that expose a Node subclass
     * via AbstractFXBeanFactory.beanClass.
     */
    Map<String, Class<? extends Node>> buildBlueprintTypeIndex() {
        Map<String, Class<? extends Node>> index = new LinkedHashMap<>(defaultBlueprintTypeIndex())
        try {
            def factories = this.getRegisteredFactories()
            factories?.each { String name, factory ->
                if (factory?.respondsTo('getBeanClass') || factory?.hasProperty('beanClass')) {
                    Class beanCls = factory?.beanClass
                    if (beanCls != null && Node.isAssignableFrom(beanCls)) {
                        index.putIfAbsent(name, (Class<? extends Node>) beanCls)
                    }
                }
            }
        } catch (Exception ignored) {
            // factory introspection not supported — fall back to static index
        }
        return index
    }

    private static Map<String, Class<? extends Node>> defaultBlueprintTypeIndex() {
        [
                // Layout
                pane        : Pane,
                region      : Region,
                group       : Group,

                vbox        : VBox,
                hbox        : HBox,
                stackPane  : StackPane,
                borderPane : BorderPane,
                gridPane   : GridPane,
                flowPane   : FlowPane,
                tilePane   : TilePane,

                // Controls
                label       : Label,
                button      : Button,
                textField  : TextField,
                textArea   : TextArea,
                checkBox   : CheckBox,
                comboBox   : ComboBox,

                listView   : ListView,
                tableView  : TableView,
                treeView   : TreeView,

                scrollPane : ScrollPane,
                splitPane  : SplitPane,
                tabPane    : TabPane,
                toolBar    : ToolBar,

                // Misc / common
                separator  : Separator,
                progressBar: ProgressBar
        ] as Map<String, Class<? extends Node>>
    }
}
