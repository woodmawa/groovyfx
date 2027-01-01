# GroovyFX

GroovyFX is a Groovy-based DSL for building JavaFX user interfaces.

This version of GroovyFX has been fully modernized for JavaFX 27, Groovy 6, and
Java 27. It focuses on correct JavaFX semantics,
a clean DSL, and stable test execution.

---

## Documentation
Comprehensive documentation is available in the `src/docs/asciidoc` directory and can be generated as HTML/PDF using the `./gradlew asciidoctor` task.

### Key Guides:
- [Getting Started](src/docs/asciidoc/getting_started.adoc)
- [Controls](src/docs/asciidoc/controls.adoc)
- [Modern Components](src/docs/asciidoc/modern_components.adoc)
- [Advanced Features](src/docs/asciidoc/advanced_features.adoc)
- [Component Authoring (SPI)](src/docs/asciidoc/component_authoring_guide.adoc)
- [Diagrams](src/docs/asciidoc/diagrams.adoc), in the separate `groovyfx-diagram` module
- [Overall Architecture](src/docs/asciidoc/overall_architecture_approach.adoc)
- [Quickstart](docs/Groovyfx-quickstart.md)
- [Migration guide](docs/Groovyfx-migration-guide.md)

## Status

**Current version:** `1.4.0`
**Latest tested stack:**
- Java 27
- Groovy 6.0.2
- OpenJFX 27.0.1.1
- Gradle 9.9.4

---

## Goals

GroovyFX aims to:

- Provide a concise, expressive DSL for JavaFX UI construction
- Preserve correct JavaFX semantics (no illegal access, no deprecated internals)
- Work cleanly on modern JDKs (module-safe, no Swing/JFXPanel hacks)
- Be testable and CI-friendly (stable JavaFX lifecycle handling)

---

## Quick example

```groovy
import groovyx.javafx.GroovyFX

GroovyFX.start {
    stage(title: 'GroovyFX', width: 400, height: 300, visible: true) {
        scene {
            vbox(spacing: 10, padding: 20) {
                label('Hello GroovyFX')
                button('Click me', onAction: { println 'Clicked!' })
            }
        }
    }
}
```

---

## Supported DSL patterns

### Item-based controls use attributes

Controls such as ListView, TableView, TreeView, ChoiceBox, and ComboBox
expect items via attributes, not nested nodes.

```groovy
listView(items: ['A', 'B', 'C'])
comboBox(items: ['X', 'Y'])
```

There is no `items {}` DSL node by default.

---

### Single-content controls accept one Node

Controls such as ScrollPane and TitledPane accept exactly one content node.

```groovy
scrollPane {
    label('Scrollable content')
}
```

Multiple children are rejected.

---

### Container semantics are explicit

Some JavaFX controls do not use `children` internally.
GroovyFX provides dedicated factories for these:

- TabPane → tabs
- SplitPane → items
- Accordion → panes
- ToolBar → items
- ButtonBar → buttons
- ScrollPane → content

These semantics are enforced and covered by contract tests.

---

## JavaFX lifecycle & testing

GroovyFX manages JavaFX startup explicitly and safely:

- JavaFX is initialized via Platform.startup
- Startup is idempotent
- Tests do not call Platform.exit
- No Swing or JFXPanel is used

This makes GroovyFX tests reliable in CI and on modern JDKs.

---

## Requirements

- Java 27 or later (the library is compiled for 27)
- Groovy 6.0.2+
- JavaFX 27.x

JavaFX must be available either via build dependencies
or a locally installed OpenJFX distribution.

---

## Build & test

```bash
./gradlew clean test
./gradlew jar
./gradlew asciidoctor   # generate docs
./gradlew publishToMavenLocal
```

---

## Reactive Store API

GroovyFX includes a lightweight reactive state store:

```groovy
def store = new Store([count: 0])
store.addReducer("increment") { state -> [count: state.count + 1] }
store.addReducer("add")       { state, n -> [count: state.count + n] }

store.dispatch("increment")
store.dispatch("add", 5)

println store.state   // [count: 6]

// Derived computed values
def countView = store.select { it.count }
countView.addListener { obs, o, n -> println "Count is now $n" }

// Subscribe
store.subscribe { state -> println "State changed: $state" }
```

---

## Known Limitations

### groovy-swing dependency

GroovyFX currently depends on `org.apache.groovy:groovy-swing` because
`SceneGraphBuilder extends FactoryBuilderSupport`, which was believed to be in the
`groovy-swing` module. In Groovy 6 that class is in the core `groovy` jar, and no
`groovy.swing` class is imported.

**Plan:** Drop the dependency and confirm that the build and tests still pass. This has
not been tried yet.

See `docs/SWING-DEPENDENCY-AUDIT.md` for full details.

---

## Roadmap

### In progress (v1.5.0)
- `groovyfx-diagram`, a new module with an editable diagram surface: zoom, selection, moving and
  resizing, edge snapping, stacking, grouping, connectors, and frames that let you reach what is underneath
- `paletteView`: drag items out, and entries that open to related tools
- 19 icons for diagrams and editing

### Completed (v1.4.0)
- Default stylesheet for the components, light and dark, built on `-gfx-*` colours an application can override
- One Action type shared by buttons, menus, the ribbon and the keyboard shortcut registry
- `UndoManager` — undo and redo history, with ready-made Undo and Redo actions
- `dialog`, `alert`, `confirm` and `prompt`
- `treeTableView` and `treeTableColumn`, with editable columns
- `popover`
- `formLayout` checks the whole form: `validate()`, `valid`, `errors`, `values`, `reset()`; and it is now responsive
- `timePicker` and `dateTimePicker`
- `colorPanel` and `colorField`
- `propertySheet`
- `colorSelector` and `colorButton`
- `sectionPane`, `editTable` and `richTextEditor`
- `settingsPane` — preferences in pages, with search, and applied together
- Fixes to `checkTreeView`, `dataGrid`, `numberField`, `currencyField` and check boxes in forms
- `runDemo` Gradle task: `./gradlew runDemo -Pdemo=PickersDemo`
- CI set up for Linux, Windows and macOS

### Completed (v1.3.0)
- Java 27, JavaFX 27, Groovy 6, Spock 2.5 and Gradle 9.9 baseline
- Full test suite passing, and every demo starts on the new versions
- `HTMLEditor` no longer crashes on JDK 27, which dropped the `jdk.jsobject` module
- Fixes to canvas operations, `scene(root: ...)`, `node(...)`, `cellFactory` / `onSelect`,
  `paletteView` render strategies and `currencyField`

### Completed (v1.2.0)
- Stepper / Wizard — `stepper` and `step`
- Keyboard shortcut registry
- CurrencyField and ProgressRing
- DataGrid sorting and pagination, TagInput limits and autocomplete
- Drag-and-drop helper methods on `Node`

### Completed (v1.1.0)
- JavaFX 25 migration
- Removal of legacy internals and illegal access
- Container semantic fixes
- Modern Component Pack:
  - Card, Badge, ToggleSwitch, Icon, IconButton, IconToggleButton
  - Ribbon (Office-style tabbed toolbar)
  - Carousel, FormLayout, FormField, ResponsivePane
  - PaletteView (TreeView + TitledPane rendering strategies)
  - Notification / NotificationService
  - PopupModuleService
- **v1.1 New Components:**
  - CommandBar — lightweight action toolbar with overflow support
  - SplitButton — primary button + attached popup menu
  - NumberField — validated numeric text field with min/max/decimal-places
  - MaskedField — text field with input mask (##/##/#### etc.)
  - DataGrid — sortable, filterable, paginated TableView wrapper
  - CheckTreeView — TreeView with tri-state checkboxes and propagation
  - Breadcrumb — navigation breadcrumb trail with overflow
  - TagInput (ChipInput) — multi-tag entry field
- Reactive State Management (Store API) — reducers, dispatch, select, subscribe
- JavaFX 25 Subscription API integration
- Responsive Layout support (ResponsivePane, FormLayout)
- Enhanced SPI for external component authoring (SceneGraphAddon / ServiceLoader)
- Blueprint system — zero-parse-cost DSL template instantiation
  - SPI bridge: registered factory types visible to Blueprint type index
- SceneGraphBuilder decomposition into trait mix-ins (builder/ package)
- PaletteView consolidation — single canonical class with TREE_VIEW / TITLED_PANE strategies
- Full Documentation refresh (Asciidoc)

### Planned (not yet scheduled)
- Design tokens beyond colour (spacing, type sizes) in the default stylesheet
- Remove the groovy-swing dependency
- Virtual/lazy rendering (VirtualFlow DSL wrapper)
- FileUpload drop-zone
- Community component library integrations

---

## License

GroovyFX is licensed under the Apache License, Version 2.0.
