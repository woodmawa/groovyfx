/*
 * SPDX-License-Identifier: Apache-2.0
 */
package groovyx.javafx

import groovyx.javafx.components.ColorPanel
import groovyx.javafx.components.ColorSelector
import groovyx.javafx.components.SimpleHtml
import groovyx.javafx.test.FxTestSupport
import javafx.event.Event
import javafx.scene.Scene
import javafx.scene.control.TextField
import javafx.scene.input.KeyCode
import javafx.scene.input.KeyEvent
import javafx.scene.paint.Color
import javafx.stage.Stage
import spock.lang.Specification

/** The parts a properties view is made of: colour selector, sections, editable table and formatted text. */
class PropertiesPartsSpec extends Specification {

    Stage stage

    def setupSpec() { GroovyFX.initJavaFX() }

    def setup() { onFx { ColorPanel.recent.clear() } }

    def cleanup() { onFx { stage?.close() } }

    private static onFx(Closure work) { FxTestSupport.runFx(work) }

    private show(javafx.scene.Parent root) {
        stage = new Stage(scene: new Scene(root, 600, 400))
        stage.show()
        root.applyCss()
        root.layout()
        root
    }

    private static press(node, KeyCode code) { Event.fireEvent(node, new KeyEvent(KeyEvent.KEY_PRESSED, '', '', code, false, false, false, false)) }

    private static button(root, String name) { (root.lookupAll('.button') + root.lookupAll('.groovyfx-colour-swatch')).find { it.accessibleText == name || it.text == name } }

    // ---- colour selector

    def "a swatch is one choice, and the default is no colour"() {
        when:
        def seen = []
        def value = onFx {
            def s = show(new SceneGraphBuilder().colorSelector(value: 'black', onSelect: { seen << it }))
            button(s, 'Blue').fire()
            button(s, 'Default').fire()
            s.value
        }
        then:
        seen == [ColorSelector.STANDARD.Blue, null]
        value == null
    }

    def "chosen colours are offered again in every selector"() {
        when:
        def found = onFx {
            def b = new SceneGraphBuilder()
            b.colorSelector().choose(Color.web('#123456'))
            button(show(b.colorSelector()), '#123456') != null
        }
        then: found
    }

    def "the button shows the colour and hands on the choice once"() {
        when:
        def seen = []
        def (before, after, open) = onFx {
            def b = new SceneGraphBuilder().colorButton(icon: 'edit', title: 'Fill colour', onSelect: { seen << it })
            show(new javafx.scene.layout.StackPane(b))
            def strip = { b.lookupAll('Rectangle').find { it.width == 16 }.fill }
            def first = strip()
            b.fire()
            button(b.popover.panel, 'Red').fire()
            [first, strip(), b.popover.showing]
        }
        then:
        before == Color.TRANSPARENT
        after == ColorSelector.STANDARD.Red
        !open
        seen == [ColorSelector.STANDARD.Red]
    }

    // ---- sections

    def "sections are made when looked at, and the choice stays for the next thing shown"() {
        when:
        def made = []
        def section = { String n -> { -> made << n; new javafx.scene.layout.VBox() } }
        def names = onFx {
            def p = show(new SceneGraphBuilder().sectionPane())
            p.show(General: section('G1'), Look: section('L1'))
            p.select('Look')
            p.show(General: section('G2'), Look: section('L2'))
            def first = p.selected
            p.show(General: section('G3'))
            def second = p.selected
            p.show(General: section('G4'), Look: section('L4'))
            [first, second, p.selected]
        }
        then:
        names == ['Look', 'General', 'Look']
        made == ['G1', 'L1', 'L2', 'G3', 'L4']
    }

    def "sections can be written in the builder"() {
        when:
        def names = onFx {
            new SceneGraphBuilder().build { sectionPane { vbox(sectionTitle: 'One') { label('1') }; label('2', sectionTitle: 'Two') } }.sectionNames
        }
        then: names == ['One', 'Two']
    }

    // ---- table

    private table(List rows, Map more = [:]) {
        show(new SceneGraphBuilder().build {
            editTable(more) {
                textColumn('Name', read: { it.name }, write: { r, v -> if (!v) throw new IllegalArgumentException('A name is needed'); r.name = v })
                choiceColumn('Kind', options: ['a', 'b'], read: { it.kind }, write: { r, v -> r.kind = v })
                checkColumn('On', read: { it.on }, write: { r, v -> r.on = v })
            }
        }.tap { it.rows = rows })
    }

    private static editor(t) { t.lookupAll('.text-field').find { it instanceof TextField } as TextField }

    def "Enter keeps the text and Escape puts it back"() {
        given: def rows = [[name: 'one', kind: 'a', on: false], [name: 'two', kind: 'a', on: true]]
        when:
        onFx {
            def t = table(rows)
            t.editRow(rows[0], 'Name')
            editor(t).text = 'changed'
            press(editor(t), KeyCode.ENTER)
            t.layout()
            t.editRow(rows[1], 'Name')
            editor(t).text = 'lost'
            press(editor(t), KeyCode.ESCAPE)
        }
        then: rows*.name == ['changed', 'two']
    }

    def "a refused value stays for putting right"() {
        given:
        def rows = [[name: 'one', kind: 'a', on: false]]
        def said = []
        when:
        def red = onFx {
            def t = table(rows, [onProblem: { said << it }])
            t.editRow(rows[0], 'Name')
            editor(t).text = ''
            press(editor(t), KeyCode.ENTER)
            def f = editor(t)
            def wrong = f.pseudoClassStates*.pseudoClassName.contains('error')
            f.text = 'right'
            press(f, KeyCode.ENTER)
            wrong
        }
        then:
        red
        said == ['A name is needed']
        rows[0].name == 'right'
    }

    def "a tick changes its row, and new rows keep the selection"() {
        given: def rows = [[name: 'one', kind: 'a', on: false], [name: 'two', kind: 'a', on: false]]
        when:
        def chosen = onFx {
            def t = table(rows)
            t.selectionModel.select(1)
            t.lookupAll('.check-box').find { it.parent.tableRow.index == 1 }.fire()
            t.rows = [[name: 'new', kind: 'a', on: false]] + rows
            t.selectionModel.selectedItem
        }
        then:
        rows*.on == [false, true]
        chosen.is(rows[1])
    }

    // ---- formatted text

    def "only harmless formatting is kept"() {
        expect: SimpleHtml.clean(given) == kept
        where:
        given                                                                        || kept
        null                                                                         || ''
        '<html dir="ltr"><head></head><body contenteditable="true"></body></html>'   || ''
        '<body><p><b>Bold</b> &amp; x&lt;y</p></body>'                               || '<p><b>Bold</b> &amp; x&lt;y</p>'
        'a<script>alert("<p>")</script>b'                                            || 'ab'
        '<img src="https://x.example/a.png" onerror="go()">text'                     || 'text'
        '<p onclick="go()" style="color: red; background-image: url(x)">hi</p>'      || '<p style="color: red">hi</p>'
        '<a href="javascript:go()">x</a>'                                            || '<a>x</a>'
        '<a href="https://example.com/a">x</a>'                                      || '<a href="https://example.com/a">x</a>'
        '<font face="Arial" color="#ff0000" size="5">x</font>'                       || '<font face="Arial" color="#ff0000" size="5">x</font>'
        '<svg onload=go()><p>in</p></svg>out'                                        || 'out'
        '<p/onclick=go()>x</p>'                                                      || '<p>x</p>'
        'a < b'                                                                      || 'a &lt; b'
        '<style>p{}</style><!-- <p>no</p> --><p>yes</p>'                             || '<p>yes</p>'
    }

    def "the plain words have a line for each paragraph"() {
        expect: SimpleHtml.plain('<p>One &amp; <i>two</i></p><p>three&nbsp;four</p>') == 'One & two\nthree four'
    }

    def "text that was given comes back, and only a change is handed on"() {
        given:
        def seen = []
        def e = onFx { show(new SceneGraphBuilder().richTextEditor(html: '<p>Hello<script>1</script></p>', onCommit: { seen << it })) }
        when: "the editor is left before it has even loaded, and again after"
        onFx { e.begin(); e.commit() }
        for (int i = 0; i < 50 && !onFx { e.current() }; i++) sleep(100)
        onFx { e.begin(); e.commit() }
        then:
        onFx { e.html } == '<p>Hello</p>'
        seen.empty
        onFx { e.lookup('.bottom-toolbar').items*.id.containsAll(['superscript', 'subscript']) }
        when: "the user came in while the page was still blank, as happens on Windows"
        onFx { e.begin(); e.before = ''; e.commit() }
        then: seen.empty
        when: "someone types"
        onFx {
            e.begin()
            e.page.engine.executeScript("document.body.innerHTML = '<p>Changed</p>'")
            e.commit()
        }
        then: seen == ['<p>Changed</p>']
    }
}
