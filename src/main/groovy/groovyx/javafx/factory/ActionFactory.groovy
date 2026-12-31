/*
 * SPDX-License-Identifier: Apache-2.0
 *
 * Copyright 2011-2021 the original author or authors.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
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
package groovyx.javafx.factory

import groovy.util.logging.Slf4j
import groovyx.javafx.appsupport.Action
import groovyx.javafx.appsupport.ActionBinding
import groovyx.javafx.components.Icon
import javafx.scene.control.Tooltip
import javafx.scene.image.Image
import javafx.scene.image.ImageView
import javafx.scene.input.KeyCombination

/**
 * @author Andres Almiray
 */
@Slf4j
class ActionFactory extends AbstractFXBeanFactory {
    ActionFactory(C) {
        super(Action, false)
    }

    private static boolean looksLikeUrl(String s) {
        // scheme:... (file:, jar:, http:, https:, etc)
        return (s ==~ /[a-zA-Z][a-zA-Z0-9+.\-]*:.+/)
    }

    @Override
    boolean onHandleNodeAttributes(FactoryBuilderSupport builder, Object node, Map attributes) {
        attributes.remove('id')
        if (attributes.accelerator instanceof CharSequence) {
            attributes.accelerator = KeyCombination.valueOf(attributes.accelerator.toString())
        }
        return Object.onHandleNodeAttributes(builder, node, attributes)
    }

    static Map extractActionParams(Map attributes) {
        Map actionParams = [:]

        actionParams.skipOnAction = attributes.remove('skipOnAction')
        actionParams.skipName = attributes.remove('skipName')
        actionParams.skipDescription = attributes.remove('skipDescription')
        actionParams.skipAccelerator = attributes.remove('skipAccelerator')
        actionParams.skipIcon = attributes.remove('skipIcon')
        actionParams.skipSelected = attributes.remove('skipSelected')
        actionParams.skipEnabled = attributes.remove('skipEnabled')

        actionParams
    }

    /** Keeps the control in step with the action. Dispose of the result to stop. */
    static ActionBinding applyAction(control, Action action, Map actionParams) {
        new ActionBinding(control, action, actionParams ?: [:])
    }

    /**
     * Accepts either:
     *  - the name of a built-in {@link Icon}, such as "undo"
     *  - a URL-like string (file:/, jar:/, http(s): etc.)
     *  - a classpath resource path (e.g. "icons/cut.png")
     *
     * If not found/invalid -> do NOT throw; just skip setting the icon.
     */
    static void setIcon(node, String iconUrl) {
        if (!iconUrl || node == null) return
        if (!node.metaClass.respondsTo(node, "graphicProperty")) return

        if (Icon.isBuiltIn(iconUrl)) {
            node.graphicProperty().set(new Icon(iconName: iconUrl))
            return
        }

        try {
            String urlString

            if (looksLikeUrl(iconUrl)) {
                urlString = iconUrl
            } else {
                def cl = Thread.currentThread().contextClassLoader

                // try as-is first (icons/cut.png)
                urlString = cl.getResource(iconUrl)?.toExternalForm()

                // fallback for demo resources (demo/icons/cut.png)
                if (!urlString && !iconUrl.startsWith("demo/")) {
                    urlString = cl.getResource("demo/$iconUrl")?.toExternalForm()
                }
            }

            if (!urlString) {
                log?.warn("Action icon resource not found on classpath: {}", iconUrl)
                return
            }

            Image image = new Image(urlString, true)
            node.graphicProperty().set(new ImageView(image: image))
        } catch (Throwable t) {
            log?.warn("Skipping action icon '{}': {}", iconUrl, t.toString())
        }
    }

    static void setTooltip(node, String text) {
        Tooltip tooltip = node.tooltipProperty().get()
        if (!tooltip) {
            tooltip = new Tooltip()
            node.tooltipProperty().set(tooltip)
        }
        tooltip.text = text
    }
}
