/*
 * SPDX-License-Identifier: Apache-2.0
 */
package groovyx.javafx.components

import javafx.beans.value.ChangeListener
import javafx.concurrent.Worker
import javafx.scene.control.Button
import javafx.scene.control.ToggleButton
import javafx.scene.control.ToolBar
import javafx.scene.control.Tooltip
import javafx.scene.layout.StackPane
import javafx.scene.web.HTMLEditor
import javafx.scene.web.WebView

/**
 * Edits formatted text: styles, fonts, sizes, colours, alignment, lists, and raised and lowered letters.
 *
 * <pre>{@code richTextEditor(id: 'notes', html: task.notes, onCommit: { html -> task.notes = html })}</pre>
 *
 * <p>{@code onCommit} is called with the new text when the user leaves the editor, if they changed it, and by
 * {@link #commit()}. Text goes in and comes out through {@link SimpleHtml#clean}, so what it holds can't run or
 * fetch anything. Style class: {@code groovyfx-rich-text}</p>
 */
class RichTextEditor extends StackPane {

    final HTMLEditor editor = new HTMLEditor()
    private String given = ''
    private boolean editing, buttonsAdded
    /** As the editor itself writes the text, noted when the user comes in. Null until it has loaded. */
    private String before

    /** Called with the changed text. */
    Closure onCommit

    RichTextEditor() {
        styleClass.add('groovyfx-rich-text')
        editor.setMinHeight(90)
        editor.setPrefHeight(200)
        children.add(editor)
        focusWithinProperty().addListener({ obs, was, now -> now ? begin() : commit() } as ChangeListener)
        editor.skinProperty().addListener({ obs, was, now -> if (now) javafx.application.Platform.runLater { prepare() } } as ChangeListener)
    }

    private WebView getPage() { editor.lookup('.web-view') as WebView }

    /** The text in the editor, or null while it is still loading, when asking for it would give nothing. */
    private String current() {
        page?.engine?.loadWorker?.state == Worker.State.SUCCEEDED ? SimpleHtml.clean(editor.htmlText) : null
    }

    private void begin() {
        if (editing) return
        editing = true
        before = current()
    }

    /** Hand over what has been typed, if anything has. */
    void commit() {
        def now = current(), was = before
        if (!isFocusWithin()) {
            editing = false
            before = null
        } else if (now != null) {
            before = now
        }
        if (was == null || now == null || now == was) return
        given = now
        onCommit?.call(now)
    }

    /** Whether the user is in here, so that the text should be left alone. */
    boolean isEditing() { editing }

    String getHtml() { editing && before != null ? current() ?: given : given }

    void setHtml(String html) {
        def clean = SimpleHtml.clean(html)
        if (clean == given) return
        given = clean
        before = null
        editor.htmlText = clean
    }

    private void prepare() {
        page?.engine?.loadWorker?.stateProperty()?.addListener({ obs, was, now ->
            if (now == Worker.State.SUCCEEDED && editing) before = current()
        } as ChangeListener)
    }

    /** The editor's own bars are filled the first time it is laid out. */
    @Override
    protected void layoutChildren() {
        super.layoutChildren()
        if (buttonsAdded) return
        editor.layout()
        addButtons()
    }

    private void addButtons() {
        def bar = editor.lookup('.bottom-toolbar') as ToolBar
        if (!bar?.items) return
        buttonsAdded = true
        int at = bar.items.findLastIndexOf { it instanceof ToggleButton } + 1     // beside bold and underline
        ['superscript': ['x\u00b2', 'Raised'], 'subscript': ['x\u2082', 'Lowered']].each { command, words ->
            def button = new Button(words[0])
            button.id = command
            button.focusTraversable = false
            button.tooltip = new Tooltip(words[1])
            button.setOnAction { page?.engine?.executeScript("document.execCommand('$command')") }
            bar.items.add(at++, button)
        }
    }
}
