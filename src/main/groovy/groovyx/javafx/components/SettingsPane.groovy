/*
 * SPDX-License-Identifier: Apache-2.0
 */
package groovyx.javafx.components

import groovyx.javafx.appsupport.Dialogs
import javafx.beans.InvalidationListener
import javafx.beans.property.ReadOnlyBooleanProperty
import javafx.beans.property.ReadOnlyBooleanWrapper
import javafx.css.PseudoClass
import javafx.event.ActionEvent
import javafx.geometry.Pos
import javafx.scene.Node
import javafx.scene.control.Button
import javafx.scene.control.ButtonBar
import javafx.scene.control.ButtonType
import javafx.scene.control.CheckBox
import javafx.scene.control.ComboBox
import javafx.scene.control.Dialog
import javafx.scene.control.Label
import javafx.scene.control.ScrollPane
import javafx.scene.control.TextField
import javafx.scene.control.ToggleButton
import javafx.scene.input.KeyCode
import javafx.scene.input.KeyEvent
import javafx.scene.layout.BorderPane
import javafx.scene.layout.HBox
import javafx.scene.layout.Region
import javafx.scene.layout.VBox
import javafx.scene.text.Font

/**
 * An application's preferences: pages down the left, a box to find a setting, and nothing changed until it is applied.
 *
 * <pre>{@code
 * def settings = new SettingsPane(defaults: [grid: false, size: 'small'], onApply: { scope, values -> save(values) })
 * settings.page('Drawing') {
 *     heading('Help with drawing')
 *     check('grid', 'Show a grid')
 *     choice('size', 'Size of icons', [small: 'Small', large: 'Large'])
 * }
 * settings.setValues([grid: true])
 * settings.dialog(title: 'Preferences', owner: stage).showAndWait()
 * }</pre>
 *
 * <p>The same settings can be kept in more than one place, such as for the open document and for new ones. Give
 * {@code scopes}, as names with their words for the user, before adding pages. A page has a switch between its scopes, and
 * {@code page('Printing', scopes: ['computer'])} limits it to some.</p>
 *
 * <p>Style classes: {@code groovyfx-settings-pane}, {@code groovyfx-settings-page}. What the search finds has the
 * pseudo-class {@code found}.</p>
 */
class SettingsPane extends BorderPane {

    private static final PseudoClass FOUND = PseudoClass.getPseudoClass('found')
    private static final String ONLY = ''
    private static final String USUAL = 'Default'
    private static final List<Double> SIZES = [8, 9, 10, 11, 12, 14, 16, 18, 20, 24]*.toDouble()
    private static List<String> families

    /** Where settings are kept: names, with the words for the user. None when there is only one place. */
    Map<String, String> scopes = [:]
    /** What {@code Restore defaults} puts back, by key. */
    Map<String, Object> defaults = [:]
    /** Called with the scope and all its values, for each scope that changed. */
    Closure onApply

    private final SectionPane sections = new SectionPane()
    private final TextField search = new TextField()
    private final Map<String, Page> pages = new LinkedHashMap<>()
    private final Map<String, Map<String, Object>> applied = [:], now = [:]
    private final ReadOnlyBooleanWrapper changed = new ReadOnlyBooleanWrapper(this, 'changed')
    private String wanted

    SettingsPane() {
        styleClass.add('groovyfx-settings-pane')
        search.promptText = 'Find a setting'
        search.id = 'settingsSearch'
        search.prefWidth = 260
        search.textProperty().addListener({ find() } as InvalidationListener)
        search.addEventHandler(KeyEvent.KEY_PRESSED) { KeyEvent e ->
            if (e.code == KeyCode.ESCAPE && search.text) { search.clear(); e.consume() }
        }
        def bar = new HBox(6, new Icon(iconName: 'search', size: 14), search)
        bar.alignment = Pos.CENTER_LEFT
        bar.styleClass.add('groovyfx-settings-search')
        setTop(bar)
        setCenter(sections)
    }

    /** Add a page. Inside the closure are the methods of {@link Page}. */
    Page page(Map options = [:], String title, @DelegatesTo(value = Page, strategy = Closure.DELEGATE_FIRST) Closure build) {
        def p = new Page(this, title, (options.scopes ?: scopes.keySet() ?: [ONLY]) as List<String>)
        build.delegate = p
        build.resolveStrategy = Closure.DELEGATE_FIRST
        build.call()
        pages[title] = p
        sections.addSection(title, p.view)
        p.refresh()
        p
    }

    // ---- values

    /** Show these as the ones in force. Settings that aren't given have their defaults. */
    void setValues(Map<String, ?> values, String scope = ONLY) {
        applied[scope] = defaults + values
        now[scope] = defaults + values
        refresh()
    }

    /** As they are in the window now, applied or not. */
    Map<String, Object> getValues(String scope = ONLY) { new LinkedHashMap<>(now[scope] ?: defaults) }

    boolean isChanged() { changed.get() }
    ReadOnlyBooleanProperty changedProperty() { changed.readOnlyProperty }

    /** Hand over what has changed. */
    void apply() {
        now.each { String scope, Map values ->
            if (values == applied[scope]) return
            applied[scope] = new LinkedHashMap<>(values)
            onApply?.call(scope, new LinkedHashMap<>(values))
        }
        check()
    }

    private void check() { changed.set(now.any { String scope, Map values -> values != applied[scope] }) }

    private void refresh() {
        pages.values().each { it.refresh() }
        check()
    }

    private String scopeOf(Page p) { wanted in p.places ? wanted : p.places[0] }

    /** Which of the scopes is being looked at, on pages that have it. */
    void setScope(String scope) { wanted = scope; refresh() }

    // ---- finding

    String getSearchText() { search.text }
    void setSearchText(String words) { search.text = words }
    List<String> getShownPages() { sections.sectionNames }
    void select(String title) { sections.select(title) }
    String getSelected() { sections.selected }

    private void find() {
        def words = search.text.toLowerCase().split(/\s+/).findAll { it }
        def hits = pages.findAll { title, p -> p.find(words) }
        sections.show(hits.collectEntries { title, p -> [title, p.view] } ?: ['Nothing found': new Label('No setting has those words.').tap { styleClass.add('groovyfx-settings-none') }])
    }

    // ---- in a window

    /**
     * A dialog with these settings, and buttons to apply them, apply and close, or cancel.
     * Options: {@code title}, {@code owner}.
     */
    Dialog<ButtonType> dialog(Map options = [:]) {
        def dialog = new Dialog<ButtonType>()
        def done = new ButtonType('Apply and close', ButtonBar.ButtonData.OK_DONE)
        dialog.title = options.title ?: 'Preferences'
        dialog.resizable = true
        dialog.dialogPane.content = this
        dialog.dialogPane.buttonTypes.setAll(done, ButtonType.CANCEL, ButtonType.APPLY)
        dialog.dialogPane.styleClass.add('groovyfx-settings-dialog')
        Dialogs.prepare(dialog, options.owner)
        // the page may still have a field open, and moving the focus keeps what is in it
        dialog.dialogPane.lookupButton(done).addEventFilter(ActionEvent.ACTION) { requestFocus(); apply() }
        def applyButton = dialog.dialogPane.lookupButton(ButtonType.APPLY)
        applyButton.addEventFilter(ActionEvent.ACTION) { ActionEvent e -> apply(); e.consume() }
        applyButton.disableProperty().bind(changed.not())
        dialog.onShown = { search.requestFocus() }
        dialog
    }

    /** One page of settings. Each setting has a key, which is its name among the values. */
    static class Page {
        final String title
        private final SettingsPane pane
        private final List<String> places
        private final VBox rows = new VBox(8)
        private final BorderPane view = new BorderPane()
        private final Map<String, ToggleButton> switches = [:]
        private final List<Closure> updaters = []
        private final Set<String> keys = new LinkedHashSet<>()
        /** What can be found, with its words. */
        private final Map<Node, String> words = new LinkedHashMap<>()
        private String under = ''
        private boolean updating

        private Page(SettingsPane pane, String title, List<String> places) {
            this.pane = pane
            this.title = title
            this.places = places
            def head = new VBox(8, new Label(title).tap { styleClass.add('groovyfx-settings-title') })
            head.styleClass.add('groovyfx-settings-head')
            if (places.size() > 1) {
                def strip = new HBox(places.collect { String s ->
                    def b = new ToggleButton()
                    b.id = "settings-scope-$s"
                    b.setOnAction { pane.setScope(s) }
                    switches[s] = b
                } as Node[])
                strip.styleClass.add('groovyfx-settings-scopes')
                head.children.add(strip)
            } else if (pane.scopes[places[0]]) {
                head.children.add(small(pane.scopes[places[0]]))
            }
            rows.styleClass.add('groovyfx-settings-rows')
            def scroll = new ScrollPane(rows)
            scroll.fitToWidth = true
            scroll.styleClass.add('groovyfx-settings-scroll')
            def restore = new Button('Restore defaults')
            restore.setOnAction { restoreDefaults() }
            def foot = new HBox(restore)
            foot.alignment = Pos.CENTER_RIGHT
            foot.styleClass.add('groovyfx-settings-foot')
            view.styleClass.add('groovyfx-settings-page')
            view.top = head
            view.center = scroll
            view.bottom = foot
        }

        private static Label small(String text) {
            def l = new Label(text)
            l.styleClass.add('groovyfx-settings-note')
            l.wrapText = true
            l.minHeight = Region.USE_PREF_SIZE
            l
        }

        /** A bold line above the settings that follow. */
        void heading(String text) {
            def l = new Label(text)
            l.styleClass.add('groovyfx-settings-heading')
            under = text
            rows.children.add(l)
        }

        /** A sentence of explanation. */
        void note(String text) { rows.children.add(small(text)) }

        CheckBox check(String key, String label) {
            def box = new CheckBox(label)
            box.minWidth = Region.USE_PREF_SIZE
            box.id = idOf(key)
            box.setOnAction { put(key, box.selected) }
            setting(key, box, label) { box.selected = it as boolean }
            box
        }

        /** One of several. {@code choices} are the values with their words. */
        ComboBox<Object> choice(String key, String label, Map<?, String> choices) {
            def box = new ComboBox<Object>()
            box.id = idOf(key)
            box.items.setAll(choices.values())
            box.setOnAction { if (!updating && box.value != null) put(key, choices.find { it.value == box.value }.key) }
            setting(key, labelled(label, box), "$label ${choices.values().join(' ')}") { box.value = choices[it] }
            box
        }

        /** A font and its size in points, as two settings. Null is the default. */
        void font(String familyKey, String sizeKey, String label) {
            def family = new ComboBox<String>(), size = new ComboBox<String>()
            family.id = idOf(familyKey)
            family.prefWidth = 190
            family.setOnShowing { if (family.items.size() <= 2) family.items.setAll([USUAL] + (families = families ?: Font.families)) }
            family.setOnAction { if (!updating && family.value != null) put(familyKey, family.value == USUAL ? null : family.value) }
            size.id = idOf(sizeKey)
            size.items.setAll([USUAL] + SIZES.collect { number(it) })
            size.setOnAction { if (!updating && size.value != null) put(sizeKey, size.value == USUAL ? null : size.value as Double) }
            def offer = { ComboBox<String> box, String value -> if (!(value in box.items)) box.items.add(value); box.value = value }
            setting(familyKey, labelled(label, family, size), "$label font size") { offer(family, it ?: USUAL) }
            keys << sizeKey
            updaters << { offer(size, valueOf(sizeKey) == null ? USUAL : number(valueOf(sizeKey) as double)) }
        }

        /**
         * Something of your own for a setting: {@code show} is called with its value, and it calls {@link #put} when the
         * user changes that. {@code text} is what the search looks in.
         */
        void custom(String key, Node node, String text, Closure show) { setting(key, node, text, show) }

        /** Several settings that one node of your own shows. {@code show} is called with their values, by name. */
        void custom(List<String> keys, Node node, String text, Closure show) {
            setting(keys[0], node, text) { show.call(keys.collectEntries { [it, valueOf(it)] }) }
            this.keys.addAll(keys.drop(1))
        }

        /** The user has set this. */
        void put(String key, Object value) {
            if (updating) return
            def values = pane.now.computeIfAbsent(place) { new LinkedHashMap<>(pane.defaults) }
            values[key] = value
            pane.check()
        }

        Object valueOf(String key) { (pane.now[place] ?: pane.defaults)[key] }

        void restoreDefaults() {
            keys.each { put(it, pane.defaults[it]) }
            refresh()
        }

        private String getPlace() { pane.scopeOf(this) }

        private static String idOf(String key) { 'setting-' + key.replace('.', '-') }

        private static String number(double d) { d == Math.rint(d) ? (d as long).toString() : d.toString() }

        private static HBox labelled(String label, Node... parts) {
            def l = new Label(label)
            l.minWidth = Region.USE_PREF_SIZE
            l.labelFor = parts[0]
            def row = new HBox(8)
            row.children.add(l)
            row.children.addAll(parts)
            row.alignment = Pos.CENTER_LEFT
            row
        }

        private void setting(String key, Node row, String text, Closure show) {
            row.styleClass.add('groovyfx-setting')
            rows.children.add(row)
            words[row] = "$title $under $text".toLowerCase()
            keys << key
            updaters << { show.call(valueOf(key)) }
        }

        private void refresh() {
            updating = true
            try {
                switches.each { s, b -> b.text = pane.scopes[s]; b.selected = s == place }
                updaters.each { it.call() }
            } finally {
                updating = false
            }
        }

        /** Mark the settings with all these words. True if there are any, or nothing is being looked for. */
        private boolean find(List<String> looked) {
            boolean any = !looked
            words.each { Node row, String text ->
                boolean hit = looked && looked.every { text.contains(it) }
                row.pseudoClassStateChanged(FOUND, hit)
                any |= hit
            }
            any
        }
    }
}
