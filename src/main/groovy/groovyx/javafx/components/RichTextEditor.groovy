/*
 * SPDX-License-Identifier: Apache-2.0
 */
package groovyx.javafx.components

import javafx.beans.value.ChangeListener
import javafx.concurrent.Worker
import javafx.scene.Node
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
        // focusWithin stays on when this is moved to another parent, so it can't be relied on
        def moved = { obs, was, now -> isInUse() ? begin() : commit() } as ChangeListener
        sceneProperty().addListener({ obs, was, now ->
            was?.focusOwnerProperty()?.removeListener(moved)
            now?.focusOwnerProperty()?.addListener(moved)
            moved.changed(null, null, null)
        } as ChangeListener)
        editor.skinProperty().addListener({ obs, was, now -> if (now) javafx.application.Platform.runLater { prepare() } } as ChangeListener)
    }

    private boolean isInUse() {
        for (Node n = scene?.focusOwner; n != null; n = n.parent) if (n.is(this)) return true
        false
    }

    private WebView getPage() { editor.lookup('.web-view') as WebView }

    /** The text in the editor, or null while it is still loading, when asking for it would give nothing. */
    private String current() {
        page?.engine?.loadWorker?.state == Worker.State.SUCCEEDED ? SimpleHtml.clean(editor.htmlText) : null
    }

    private void begin() {
        if (editing) return
        editing = true
        before = loaded()
    }

    /** The text as the editor writes it, or null while it still shows the blank page it starts with. */
    private String loaded() {
        def now = current()
        !now && given ? null : now
    }

    /** Hand over what has been typed, if anything has. */
    void commit() {
        if (!editing) return
        def now = current(), was = before
        if (!isInUse()) {
            editing = false
            before = null
        } else if (now != null) {
            before = now
        }
        if (was == null || now == null || now == was || now == given) return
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
            if (now == Worker.State.SUCCEEDED && editing) before = loaded()
        } as ChangeListener)
        // it may have loaded before anyone was listening
        if (editing && before == null) before = loaded()
    }

    /** The editor's own bars are filled the first time it is laid out. */
    @Override
    protected void layoutChildren() {
        super.layoutChildren()
        if (buttonsAdded) return
        editor.layout()
        addButtons()
    }

    private static final String TABLE = '<table border="1"><tr><td>&nbsp;</td><td>&nbsp;</td><td>&nbsp;</td></tr><tr><td>&nbsp;</td><td>&nbsp;</td><td>&nbsp;</td></tr></table><p></p>'

    /** What the editor leaves out, put beside bold and underline, and undo and redo at the front. */
    private void addButtons() {
        def bar = editor.lookup('.bottom-toolbar') as ToolBar
        if (!bar?.items) return
        buttonsAdded = true
        int at = bar.items.findLastIndexOf { it instanceof ToggleButton } + 1
        bar.items.addAll(at, [command('superscript', 'x\u00b2', 'Raised'), command('subscript', 'x\u2082', 'Lowered'),
                              command('insertHTML', '\u229e', 'Insert a table', TABLE)])
        bar.items.addAll(0, [command('undo', new Icon(iconName: 'undo', size: 14), 'Undo'), command('redo', new Icon(iconName: 'redo', size: 14), 'Redo')])
    }

    private Button command(String name, Object face, String words, String value = '') {
        def button = face instanceof Icon ? new Button(null, face) : new Button(face.toString())
        button.id = name
        button.focusTraversable = false
        button.tooltip = new Tooltip(words)
        button.accessibleText = words
        button.setOnAction { page?.engine?.executeScript("document.execCommand('$name', false, '$value')") }
        button
    }
}
