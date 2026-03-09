/*
 * SPDX-License-Identifier: Apache-2.0
 *
 * Copyright 2011-2025 the original author or authors.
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
package groovyx.javafx.components

import javafx.beans.property.SimpleStringProperty
import javafx.beans.property.StringProperty
import javafx.collections.FXCollections
import javafx.collections.ListChangeListener
import javafx.collections.ObservableList
import javafx.scene.control.Hyperlink
import javafx.scene.control.Label
import javafx.scene.layout.HBox

/**
 * A breadcrumb navigation control that displays a trail of clickable crumbs.
 *
 * Usage via DSL:
 * <pre>
 *   breadcrumb(separator: ' / ') {
 *       crumb('Home', onAction: { ... })
 *       crumb('Products', onAction: { ... })
 *       crumb('Details')
 *   }
 * </pre>
 *
 * Style class: {@code groovyfx-breadcrumb}
 */
class Breadcrumb extends HBox {

    private final ObservableList<BreadcrumbItem> crumbs = FXCollections.observableArrayList()
    private final StringProperty separator = new SimpleStringProperty(this, 'separator', ' / ')

    Breadcrumb() {
        styleClass.add('groovyfx-breadcrumb')
        spacing = 0
        crumbs.addListener({ ListChangeListener.Change<? extends BreadcrumbItem> c -> rebuild() } as ListChangeListener)
        separator.addListener { obs, old, nv -> rebuild() }
    }

    private void rebuild() {
        children.clear()
        for (int i = 0; i < crumbs.size(); i++) {
            BreadcrumbItem item = crumbs[i]
            boolean isLast = (i == crumbs.size() - 1)

            if (isLast) {
                Label lbl = new Label(item.label)
                lbl.styleClass.add('groovyfx-breadcrumb-current')
                children.add(lbl)
            } else {
                Hyperlink link = new Hyperlink(item.label)
                link.styleClass.add('groovyfx-breadcrumb-link')
                if (item.onAction) {
                    link.onAction = { e -> item.onAction.call(e) }
                }
                children.add(link)

                Label sep = new Label(getSeparator())
                sep.styleClass.add('groovyfx-breadcrumb-separator')
                children.add(sep)
            }
        }
    }

    /** Add a crumb (called by DSL factory). */
    void addCrumb(BreadcrumbItem item) {
        crumbs.add(item)
    }

    /** Convenience method to add a crumb by label. */
    void crumb(String label, Closure onAction = null) {
        crumbs.add(new BreadcrumbItem(label, onAction))
    }

    ObservableList<BreadcrumbItem> getCrumbs() { crumbs }

    String getSeparator() { separator.get() }
    void setSeparator(String s) { separator.set(s) }
    StringProperty separatorProperty() { separator }
}
