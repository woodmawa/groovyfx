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
package groovyx.javafx

import groovy.lang.DelegatesTo
import groovy.transform.CompileStatic
import groovy.util.logging.Slf4j
import groovyx.javafx.animation.TargetHolder
import groovyx.javafx.appsupport.Dialogs
import groovyx.javafx.builder.*
import groovyx.javafx.canvas.*
import groovyx.javafx.components.IconButton
import groovyx.javafx.components.Notification
import groovyx.javafx.components.PaletteView
import groovyx.javafx.event.GroovyCallback
import groovyx.javafx.event.GroovyEventHandler
import groovyx.javafx.factory.*
import groovyx.javafx.factory.animation.KeyFrameFactory
import groovyx.javafx.factory.animation.KeyFrameWrapper
import groovyx.javafx.factory.animation.KeyValueFactory
import groovyx.javafx.factory.animation.KeyValueSubFactory
import groovyx.javafx.factory.animation.TimelineFactory
import groovyx.javafx.module.CachedModule
import groovyx.javafx.module.ModuleRegistry
import groovyx.javafx.module.UIModule
import groovyx.javafx.module.blueprint.BlueprintModule
import groovyx.javafx.module.blueprint.BlueprintRecordingBuilder
import groovyx.javafx.spi.SceneGraphAddon
import javafx.animation.*
import javafx.application.Platform
import javafx.beans.InvalidationListener
import javafx.beans.value.ChangeListener
import javafx.beans.value.ObservableValue
import javafx.concurrent.Worker
import javafx.geometry.HPos
import javafx.geometry.Orientation
import javafx.geometry.Pos
import javafx.geometry.VPos
import javafx.scene.Group
import javafx.scene.Node
import javafx.scene.Parent
import javafx.scene.Scene
import javafx.scene.chart.*
import javafx.scene.control.*
import javafx.scene.effect.*
import javafx.scene.image.Image
import javafx.scene.image.ImageView
import javafx.scene.layout.*
import javafx.scene.paint.Color
import javafx.scene.shape.*
import javafx.scene.text.Text
import javafx.scene.text.TextFlow
import javafx.scene.transform.*
import javafx.stage.Stage
import javafx.stage.Window
import javafx.util.Duration
import org.codehaus.groovy.runtime.MethodClosure

import java.util.function.Consumer

import static groovyx.javafx.GroovyFXEnhancer.*

/**
 * SceneGraphBuilder
 *
 * GroovyFX DSL builder for JavaFX.
 * Registration methods are decomposed into traits in groovyx.javafx.builder.
 */
@Slf4j
class SceneGraphBuilder extends FactoryBuilderSupport
        implements CoreRegistrations, ControlRegistrations, VisualRegistrations,
                   MediaWebRegistrations, AnimationRegistrations,
                   AddonSupport, BlueprintSupport, UtilityMethods {

    static final String DELEGATE_PROPERTY_OBJECT_ID = "_delegateProperty:id"
    static final String DEFAULT_DELEGATE_PROPERTY_OBJECT_ID = "id"

    static final String DELEGATE_PROPERTY_OBJECT_FILL = "_delegateProperty:fill"
    static final String DEFAULT_DELEGATE_PROPERTY_OBJECT_FILL = "fill"

    static final String DELEGATE_PROPERTY_OBJECT_STROKE = "_delegateProperty:stroke"
    static final String DEFAULT_DELEGATE_PROPERTY_OBJECT_STROKE = "stroke"

    static final String CONTEXT_SCENE_KEY = "CurrentScene"
    static final String CONTEXT_DIVIDER_KEY = "CurrentDividers"

    private static final Random random = new Random()

    private Scene currentScene

    // Prevent re-registering factories if initialize() is called more than once
    private boolean initialized = false
    private boolean addonsLoaded = false

    static {
        enhanceClasses()
    }

    SceneGraphBuilder(boolean init = true) {
        super(init)
        if (init)
            initialize()
    }

    SceneGraphBuilder(Stage primaryStage, boolean init = true) {
        super(init)
        this.variables.primaryStage = primaryStage
        if (init)
            initialize()
    }

    // ---- IDE-friendly explicit DSL entrypoint (works with registered PrimaryStageFactory) ----
    @CompileStatic
    Stage primaryStage(@DelegatesTo(strategy = Closure.DELEGATE_FIRST, value = Stage) Closure cl) {
        return (Stage) invokeMethod("primaryStage", (Object) cl)
    }

    @CompileStatic
    Stage primaryStage(Map attrs,
                       @DelegatesTo(strategy = Closure.DELEGATE_FIRST, value = Stage) Closure cl) {
        return (Stage) invokeMethod("primaryStage", (Object) ([attrs, cl] as Object[]))
    }

    Stage getPrimaryStage() { return (Stage) variables.primaryStage }

    Scene getCurrentScene() { return currentScene }
    void setCurrentScene(Scene scene) { this.currentScene = scene }

    /** Used by AddonSupport trait to guard against premature loading. */
    boolean isInitialized() { initialized }

    /** Show a message and wait. See {@link Dialogs#alert}. */
    void alert(Map options = [:], Object message) { Dialogs.alert(options, message) }

    /** Ask a yes or no question. See {@link Dialogs#confirm}. */
    boolean confirm(Map options = [:], Object message) { Dialogs.confirm(options, message) }

    /** Ask for a line of text; null when cancelled. See {@link Dialogs#prompt}. */
    String prompt(Map options = [:], Object message) { Dialogs.prompt(options, message) }

    SceneGraphBuilder defer(Closure c) {
        Platform.runLater { c.call() }
        return this
    }

    @Override
    protected Factory resolveFactory(Object name, Map attributes, Object value) {
        // First, see if parent factory has a factory, if not, go to the builder.
        Factory factory = null
        Factory parent = getParentFactory()
        if (parent != null && parent instanceof AbstractFXBeanFactory) {
            factory = parent.resolveFactory(name, attributes, value)
        }
        if (factory) {
            // This is actually done in super.resolveFactory; do it here for child factory path.
            getProxyBuilder().getContext().put(CHILD_BUILDER, getProxyBuilder())
        } else {
            factory = super.resolveFactory(name, attributes, value)
        }
        return factory
    }

    // ---- Bean factory routing ----
    @Override
    void registerBeanFactory(String nodeName, String groupName, Class beanClass) {
        if (ContextMenu.isAssignableFrom(beanClass)) {
            registerFactory nodeName, groupName, new ContextMenuFactory()
        } else if (MenuBar.isAssignableFrom(beanClass) ||
                MenuButton.isAssignableFrom(beanClass) ||
                SplitMenuButton.isAssignableFrom(beanClass)) {
            registerFactory nodeName, groupName, new MenuFactory(beanClass)
        } else if (MenuItem.isAssignableFrom(beanClass)) {
            registerFactory nodeName, groupName, new MenuItemFactory(beanClass)
        } else if (TreeItem.isAssignableFrom(beanClass)) {
            registerFactory nodeName, groupName, new TreeItemFactory(beanClass)
        } else if (TableView.isAssignableFrom(beanClass) || TableColumn.isAssignableFrom(beanClass)) {
            registerFactory nodeName, groupName, new TableFactory(beanClass)
        } else if (Labeled.isAssignableFrom(beanClass)) {
            registerFactory nodeName, groupName, new LabeledFactory(beanClass)
        } else if (Control.isAssignableFrom(beanClass)) {
            registerFactory nodeName, groupName, new ControlFactory(beanClass)
        } else if (Scene.isAssignableFrom(beanClass)) {
            registerFactory nodeName, groupName, new SceneFactory(beanClass)
        } else if (Tab.isAssignableFrom(beanClass)) {
            registerFactory nodeName, groupName, new TabFactory(beanClass)
        } else if (Text.isAssignableFrom(beanClass)) {
            registerFactory nodeName, groupName, new TextFactory(beanClass)
        } else if (Shape.isAssignableFrom(beanClass)) {
            registerFactory nodeName, groupName, new ShapeFactory(beanClass)
        } else if (Transform.isAssignableFrom(beanClass)) {
            registerFactory nodeName, groupName, new TransformFactory(beanClass)
        } else if (Effect.isAssignableFrom(beanClass)) {
            registerFactory nodeName, groupName, new EffectFactory(beanClass)
        } else if (Parent.isAssignableFrom(beanClass)) {
            registerFactory nodeName, groupName, new ContainerFactory(beanClass)
        } else if (Window.isAssignableFrom(beanClass)) {
            registerFactory nodeName, groupName, new StageFactory(beanClass)
        } else if (XYChart.isAssignableFrom(beanClass)) {
            registerFactory nodeName, groupName, new XYChartFactory(beanClass)
        } else if (PieChart.isAssignableFrom(beanClass)) {
            registerFactory nodeName, groupName, new PieChartFactory(beanClass)
        } else if (Axis.isAssignableFrom(beanClass)) {
            registerFactory nodeName, groupName, new AxisFactory(beanClass)
        } else if (XYChart.Series.isAssignableFrom(beanClass)) {
            registerFactory nodeName, groupName, new XYSeriesFactory(beanClass)
        } else if (CanvasOperation.isAssignableFrom(beanClass)) {
            registerFactory nodeName, groupName, new CanvasOperationFactory(beanClass)
        } else if (Node.isAssignableFrom(beanClass)) {
            registerFactory nodeName, groupName, new NodeFactory(beanClass)
        } else {
            super.registerBeanFactory(nodeName, groupName, beanClass)
        }
    }

    // ---- Helper: safe registration (doesn't crash builder init if optional class missing) ----
    void safeRegisterFactory(String name, Factory factory) {
        try {
            registerFactory(name, factory)
        } catch (Throwable t) {
            log.warn("Skipping factory '${name}' (${factory?.class?.name}): ${t.message}")
        }
    }

    /**
     * Compatibility API.
     * Run this closure in the builder. A closure that takes a parameter receives the primary stage
     * (null when the builder was created without one).
     */
    Object build(@DelegatesTo(value = SceneGraphBuilder, strategy = Closure.DELEGATE_FIRST) Closure c) {
        c = c.rehydrate(this, c.owner, c.thisObject)
        c.resolveStrategy = Closure.DELEGATE_FIRST
        return c.maximumNumberOfParameters > 0 ? c.call(getPrimaryStage()) : c.call()
    }

    // ---- Common named constants / shortcuts ----
    private static final Map propertyMap = [
            horizontal: Orientation.HORIZONTAL,
            vertical: Orientation.VERTICAL,
            ease_both: Interpolator.EASE_BOTH,
            easeboth: Interpolator.EASE_BOTH,
            easein: Interpolator.EASE_IN,
            ease_in: Interpolator.EASE_IN,
            easeout: Interpolator.EASE_OUT,
            ease_out: Interpolator.EASE_OUT,
            discrete: Interpolator.DISCRETE,
            linear: Interpolator.LINEAR,
            indefinite: Timeline.INDEFINITE,

            top_left: Pos.TOP_LEFT,
            top_center: Pos.TOP_CENTER,
            top_right: Pos.TOP_RIGHT,
            center_left: Pos.CENTER_LEFT,
            center: Pos.CENTER,
            center_right: Pos.CENTER_RIGHT,
            bottom_left: Pos.BOTTOM_LEFT,
            bottom_center: Pos.BOTTOM_CENTER,
            bottom_right: Pos.BOTTOM_RIGHT,
            baseline_center: Pos.BASELINE_CENTER,
            baseline_right: Pos.BASELINE_RIGHT,
            baseline_left: Pos.BASELINE_LEFT,

            HORIZONTAL: Orientation.HORIZONTAL,
            VERTICAL: Orientation.VERTICAL,
            EASEBOTH: Interpolator.EASE_BOTH,
            EASE_BOTH: Interpolator.EASE_BOTH,
            EASEIN: Interpolator.EASE_IN,
            EASE_IN: Interpolator.EASE_IN,
            EASEOUT: Interpolator.EASE_OUT,
            EASE_OUT: Interpolator.EASE_OUT,
            DISCRETE: Interpolator.DISCRETE,
            LINEAR: Interpolator.LINEAR,
            INDEFINITE: Timeline.INDEFINITE,
            TOP: VPos.TOP,
            BOTTOM: VPos.BOTTOM,
            LEFT: HPos.LEFT,
            RIGHT: HPos.RIGHT,
            TOP_LEFT: Pos.TOP_LEFT,
            TOP_CENTER: Pos.TOP_CENTER,
            TOP_RIGHT: Pos.TOP_RIGHT,
            CENTER_LEFT: Pos.CENTER_LEFT,
            CENTER: Pos.CENTER,
            CENTER_RIGHT: Pos.CENTER_RIGHT,
            BOTTOM_LEFT: Pos.BOTTOM_LEFT,
            BOTTOM_CENTER: Pos.BOTTOM_CENTER,
            BOTTOM_RIGHT: Pos.BOTTOM_RIGHT,
            BASELINE_CENTER: Pos.BASELINE_CENTER,
            BASELINE_RIGHT: Pos.BASELINE_RIGHT,
            BASELINE_LEFT: Pos.BASELINE_LEFT
    ]

    private static final Closure postCompletionDelegate = { FactoryBuilderSupport builder, Object parent, Object node ->
        if (isInstanceOf(parent, "javafx.scene.media.MediaView") && isInstanceOf(node, "javafx.scene.media.MediaPlayer")) {
            parent.mediaPlayer = node
        } else if (parent instanceof Stage && node instanceof Scene) {
            parent.scene = node
        } else if (node instanceof FXMLLoaderBuilder) {
            node = node.build()
        }
    }

    // Strongly typed + removes id from attrs so it doesn't leak into bean properties.
    private static final Closure idDelegate = { FactoryBuilderSupport builder, node, Map attributes ->
        def id = attributes?.remove("id")
        if (id != null) {
            builder.setVariable(id.toString(), node)
            if (node instanceof groovyx.javafx.appsupport.Action) node.id = id.toString()
        }
    }

    private static boolean isInstanceOf(Object obj, String fqcn) {
        if (obj == null) return false
        Class<?> c = obj.getClass()
        while (c != null) {
            if (c.getName() == fqcn) return true
            c = c.getSuperclass()
        }
        return false
    }

    private void initialize() {
        if (initialized) return
        initialized = true

        this[DELEGATE_PROPERTY_OBJECT_ID] = DEFAULT_DELEGATE_PROPERTY_OBJECT_ID
        this[DELEGATE_PROPERTY_OBJECT_FILL] = DEFAULT_DELEGATE_PROPERTY_OBJECT_FILL
        this[DELEGATE_PROPERTY_OBJECT_STROKE] = DEFAULT_DELEGATE_PROPERTY_OBJECT_STROKE

        addPostNodeCompletionDelegate(postCompletionDelegate)
        addAttributeDelegate(NodeFactory.attributeDelegate)
        addAttributeDelegate(idDelegate)

        // register DSL factories (PER INSTANCE)
        def registrations = [
                this.&registerStages,
                this.&registerNodes,
                this.&registerContainers,
                this.&registerComponentWidgets,     // register new widgets and components added during rebuild
                this.&registerRibbon,               // add new ribbon menus
                this.&registerShapes,
                this.&registerTransforms,
                this.&registerEffects,
                this.&registerCharts,
                this.&registerControls,
                this.&registerMenus,
                this.&registerMedia,
                this.&registerWeb,
                this.&registerEventHandlers,
                this.&registerBinding,
                this.&registerThreading,
                this.&registerCanvas,
                this.&registerTransition
        ]

        registrations.each { Closure c -> c.call() }

        // Public API: define any special/legacy colors as variables
        setVariable("groovyblue", Color.rgb(99, 152, 170))
        setVariable("GROOVYBLUE", Color.rgb(99, 152, 170))

        // Optional: common CSS color names
        def commonColorNames = [
                "black", "white", "red", "green", "blue", "yellow", "cyan", "magenta",
                "gray", "grey", "lightgray", "darkgray", "orange", "pink", "purple", "brown",
                "transparent"
        ]
        commonColorNames.each { n ->
            try {
                def c = Color.web(n)
                setVariable(n, c)
                setVariable(n.toUpperCase(), c)
            } catch (ignored) {
                // ignore if not recognized in this JavaFX version
            }
        }

        propertyMap.each { name, value -> setVariable(name, value) }

        // Discover external component libraries (SPI)
        loadAddonsOnce(addonsLoaded) { addonsLoaded = true }
    }
}
