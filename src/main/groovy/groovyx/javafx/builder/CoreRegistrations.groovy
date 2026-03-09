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

import groovy.util.Factory
import groovyx.javafx.event.GroovyEventHandler
import groovyx.javafx.factory.*
import javafx.scene.Group
import javafx.scene.Node
import javafx.scene.Parent
import javafx.scene.image.Image
import javafx.scene.image.ImageView
import javafx.scene.layout.*
import javafx.stage.Stage

/**
 * Trait providing stage, node, and container factory registrations for SceneGraphBuilder.
 */
trait CoreRegistrations {

    abstract void registerFactory(String name, Factory factory)
    abstract void safeRegisterFactory(String name, Factory factory)

    void registerStages() {
        registerFactory "stage", new StageFactory(Stage)
        registerFactory "primaryStage", new PrimaryStageFactory(Stage)
        registerFactory "popup", new PopupFactory()

        // Choosers are not stages; register if available in this build.
        safeRegisterFactory("fileChooser", new FileChooserFactory())
        safeRegisterFactory("directoryChooser", new DirectoryChooserFactory())

        registerFactory "filter", new FilterFactory()

        registerFactory "onHidden", new ClosureHandlerFactory(GroovyEventHandler)
        registerFactory "onHiding", new ClosureHandlerFactory(GroovyEventHandler)
        registerFactory "onShowing", new ClosureHandlerFactory(GroovyEventHandler)
        registerFactory "onShown", new ClosureHandlerFactory(GroovyEventHandler)
        registerFactory "onCloseRequest", new ClosureHandlerFactory(GroovyEventHandler)
    }

    void registerNodes() {
        registerFactory "bean", new CustomNodeFactory(Object)
        registerFactory "node", new CustomNodeFactory(Node)
        registerFactory "nodes", new CustomNodeFactory(List, true)
        registerFactory "container", new CustomNodeFactory(Parent)

        registerFactory "imageView", new ImageViewFactory(ImageView)
        registerFactory "image", new ImageFactory(Image)
        registerFactory "clip", new ClipFactory(ClipHolder)
        registerFactory "fxml", new FXMLFactory()

        registerFactory "fxaction", new ActionFactory()
        registerFactory "actions", new CollectionFactory()
        registerFactory "noparent", new CollectionFactory()
    }

    void registerContainers() {
        registerFactory "scene", new SceneFactory(javafx.scene.Scene)
        registerFactory "stylesheets", new StylesheetFactory(List)
        registerFactory "stylesheet", new StylesheetFactory(List)   // alias
        registerFactory "resource", new ResourceFactory()

        registerFactory "pane", new ContainerFactory(Pane)
        registerFactory "region", new ContainerFactory(Region)
        registerFactory "anchorPane", new ContainerFactory(AnchorPane)
        registerFactory "borderPane", new ContainerFactory(BorderPane)
        registerFactory "flowPane", new ContainerFactory(FlowPane)
        registerFactory "hbox", new ContainerFactory(HBox)
        registerFactory "vbox", new ContainerFactory(VBox)
        registerFactory "stackPane", new ContainerFactory(StackPane)
        registerFactory "tilePane", new ContainerFactory(TilePane)
        registerFactory "group", new ContainerFactory(Group)
        registerFactory "gridPane", new ContainerFactory(GridPane)
        registerFactory "textFlow", new ContainerFactory(javafx.scene.text.TextFlow)

        registerFactory "constraint", new GridConstraintFactory(GridConstraint)
        registerFactory "rowConstraints", new GridConstraintFactory(RowConstraints)
        registerFactory "columnConstraints", new GridConstraintFactory(ColumnConstraints)

        registerFactory "row", new GridRowColumnFactory(GridRow)
        registerFactory "column", new GridRowColumnFactory(GridColumn)

        registerFactory "top", new BorderPanePositionFactory("top")
        registerFactory "bottom", new BorderPanePositionFactory("bottom")
        registerFactory "left", new BorderPanePositionFactory("left")
        registerFactory "right", new BorderPanePositionFactory("right")
        registerFactory "center", new BorderPanePositionFactory("center")
    }
}
