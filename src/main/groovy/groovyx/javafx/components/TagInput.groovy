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

import javafx.beans.property.BooleanProperty
import javafx.beans.property.IntegerProperty
import javafx.beans.property.SimpleBooleanProperty
import javafx.beans.property.SimpleIntegerProperty
import javafx.beans.property.SimpleStringProperty
import javafx.beans.property.StringProperty
import javafx.collections.FXCollections
import javafx.collections.ListChangeListener
import javafx.collections.ObservableList
import javafx.geometry.Insets
import javafx.scene.AccessibleRole
import javafx.scene.control.Button
import javafx.scene.control.ContextMenu
import javafx.scene.control.Label
import javafx.scene.control.MenuItem
import javafx.scene.control.TextField
import javafx.scene.input.KeyCode
import javafx.scene.layout.FlowPane
import javafx.scene.layout.HBox

/**
 * A tag/chip input control that lets users enter and remove text tags.
 *
 * <h3>v1.2 additions</h3>
 * <ul>
 *   <li>{@link #setMaxTags(int)} — limit the number of tags (-1 = unlimited)</li>
 *   <li>{@link #setAllowDuplicates(boolean)} — whether duplicate tags are accepted</li>
 *   <li>{@link #getSuggestions()} — autocomplete suggestions (shows filtered {@code ContextMenu})</li>
 * </ul>
 *
 * Press {@code Enter} or {@code ,} to confirm a tag. Each tag renders as a
 * chip with an × remove button.
 *
 * Style classes:
 * <ul>
 *   <li>{@code groovyfx-tag-input} — outer FlowPane</li>
 *   <li>{@code groovyfx-tag-chip} — each chip container</li>
 *   <li>{@code groovyfx-tag-remove} — × remove button on each chip</li>
 * </ul>
 */
class TagInput extends FlowPane {

    private final ObservableList<String> tags = FXCollections.observableArrayList()
    private final ObservableList<String> suggestions = FXCollections.observableArrayList()
    private final StringProperty placeholder = new SimpleStringProperty(this, 'placeholder', 'Add tag...')
    private final IntegerProperty maxTags = new SimpleIntegerProperty(this, 'maxTags', -1)
    private final BooleanProperty allowDuplicates = new SimpleBooleanProperty(this, 'allowDuplicates', false)
    private TextField inputField
    private ContextMenu suggestionMenu

    TagInput() {
        setAccessibleRole(AccessibleRole.TEXT_FIELD)
        styleClass.add('groovyfx-tag-input')
        hgap = 4
        vgap = 4
        padding = new Insets(4)

        inputField = new TextField()
        inputField.promptText = getPlaceholder()
        inputField.prefWidth = 100
        placeholder.addListener { obs, old, nv -> inputField.promptText = nv }

        suggestionMenu = new ContextMenu()

        inputField.textProperty().addListener { obs, old, nv -> updateSuggestions(nv as String) }

        inputField.setOnKeyPressed { e ->
            if (e.code == KeyCode.ENTER || e.code == KeyCode.COMMA) {
                suggestionMenu.hide()
                commitTag()
                e.consume()
            } else if (e.code == KeyCode.BACK_SPACE && inputField.text.isEmpty() && !tags.isEmpty()) {
                tags.remove(tags.size() - 1)
            } else if (e.code == KeyCode.ESCAPE) {
                suggestionMenu.hide()
            }
        }

        tags.addListener({ ListChangeListener.Change<? extends String> c -> rebuildChips() } as ListChangeListener)
        rebuildChips()
    }

    private void updateSuggestions(String text) {
        suggestionMenu.items.clear()
        if (!text || suggestions.isEmpty()) {
            suggestionMenu.hide()
            return
        }
        def filtered = suggestions.findAll { it.toLowerCase().contains(text.toLowerCase()) }
        if (filtered.isEmpty()) {
            suggestionMenu.hide()
            return
        }
        filtered.each { String suggestion ->
            MenuItem item = new MenuItem(suggestion)
            item.onAction = { e ->
                suggestionMenu.hide()
                inputField.text = suggestion
                commitTag()
            }
            suggestionMenu.items.add(item)
        }
        if (inputField.scene?.window) {
            def bounds = inputField.localToScreen(inputField.boundsInLocal)
            if (bounds) {
                suggestionMenu.show(inputField, bounds.minX, bounds.maxY)
            }
        }
    }

    private void commitTag() {
        String text = inputField.text?.trim()?.replace(',', '')
        if (text) {
            addTag(text)
            inputField.clear()
        }
    }

    private void rebuildChips() {
        children.clear()
        for (String tag : tags) {
            children.add(buildChip(tag))
        }
        children.add(inputField)
    }

    private HBox buildChip(String tag) {
        Label lbl = new Label(tag)
        Button removeBtn = new Button('×')
        removeBtn.styleClass.add('groovyfx-tag-remove')
        removeBtn.onAction = { e -> tags.remove(tag) }

        HBox chip = new HBox(lbl, removeBtn)
        chip.styleClass.add('groovyfx-tag-chip')
        chip.spacing = 2
        chip
    }

    /** Add a tag programmatically. Respects maxTags and allowDuplicates. */
    void addTag(String tag) {
        if (!tag) return
        int max = getMaxTags()
        if (max > 0 && tags.size() >= max) return
        if (!getAllowDuplicates() && tags.contains(tag)) return
        tags.add(tag)
    }

    /** Remove a tag programmatically. */
    void removeTag(String tag) { tags.remove(tag) }

    ObservableList<String> getTags() { tags }

    /** Populate this list to enable autocomplete suggestions. */
    ObservableList<String> getSuggestions() { suggestions }

    String getPlaceholder() { placeholder.get() }
    void setPlaceholder(String p) { placeholder.set(p) }
    StringProperty placeholderProperty() { placeholder }

    int getMaxTags() { maxTags.get() }
    void setMaxTags(int v) { maxTags.set(v) }
    IntegerProperty maxTagsProperty() { maxTags }

    boolean getAllowDuplicates() { allowDuplicates.get() }
    void setAllowDuplicates(boolean v) { allowDuplicates.set(v) }
    BooleanProperty allowDuplicatesProperty() { allowDuplicates }
}
