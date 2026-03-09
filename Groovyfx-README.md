# GroovyFX

GroovyFX is a Groovy-based DSL for building JavaFX user interfaces.

This version of GroovyFX has been fully modernized for JavaFX 25, Groovy 5, and
modern Java runtimes (Java 21 / 25). It focuses on correct JavaFX semantics,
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
- [Overall Architecture](src/docs/asciidoc/overall_architecture_approach.adoc)

## Status

**Current version:** `1.2.0`
**Latest tested stack:**
- Java 25 (LTS)
- Groovy 5.0.4
- OpenJFX 25.0.1
- Gradle 9.1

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
import groovyx.javafx.SceneGraphBuilder

new SceneGraphBuilder().build {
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

- Java 25 (JDK 25+ recommended)
- Groovy 5.0.4+
- JavaFX 25.x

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
`SceneGraphBuilder extends FactoryBuilderSupport`, which is declared in the
`groovy-swing` module. No actual Swing code is used.

**Root cause:** `FactoryBuilderSupport` provides the builder DSL mechanism
(factory registration, attribute delegation, node lifecycle hooks).

**Plan:** Migrate `SceneGraphBuilder` to a custom `GroovyFXBuilderSupport` base
class in v1.2, removing the groovy-swing dependency entirely.

See `docs/SWING-DEPENDENCY-AUDIT.md` for full details.

---

## Roadmap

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

### Planned (v1.2)
- Remove groovy-swing dependency (migrate off FactoryBuilderSupport)
- Virtual/lazy rendering (VirtualFlow DSL wrapper)
- Design token / CSS custom property system
- Stepper / Wizard component
- DatePicker / TimePicker enhanced wrappers
- ColorPicker enhanced wrapper
- FileUpload drop-zone
- Keyboard shortcut registry (extends ActionRegistry)
- Continuous CI matrix expansion
- Community component library integrations

---

## License

GroovyFX is licensed under the Apache License, Version 2.0.
