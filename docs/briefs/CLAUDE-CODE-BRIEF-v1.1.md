# GroovyFX Uplift Brief — v1.1 (Claude Code Implementation)

**Target version:** `1.1.0` (bump from `1.0.0` in `gradle.properties`)  
**Scope:** Structural refactoring, defect resolution, palette consolidation, Blueprint/SPI bridge, and parity-gap component additions.  
**Build validation:** Will runs `./gradlew clean test` and `./gradlew publishToMavenLocal` manually on Windows after review. You cannot run builds from the container — see the CRITICAL section.

---

## CRITICAL — Environment Constraints (Read First)

**This project lives on Windows at `C:/Users/willw/IdeaProjects/groovyfx/`.**  
Claude Code runs in a Linux container. This means:

### ❌ DO NOT use bash for file operations

Bash cannot access Windows paths. Every `ls`, `grep`, `cat`, `find`, `cp`, `rm` against Windows paths will fail with exit code 127 or "No such file or directory". Do not attempt them.

This includes patterns like:
```bash
# ALL OF THESE WILL FAIL — do not use
ls "C:\Users\willw\..."         # Windows path in bash = broken
grep -r "pattern" src/          # relative path only works from Windows CWD
cat build.gradle                 # no CWD on Windows from Linux container
find src -name "*.groovy"        # ditto
```

### ✅ USE the MCP filesystem tools for ALL file operations

You have access to `groovy-filesystem` MCP tools that operate directly on the Windows filesystem. Use these for everything:

| Task | MCP tool to use |
|------|-----------------|
| List directory contents | `file_list action=children path=C:/Users/willw/...` |
| Search for files by name | `file_search action=name path=... options.filePattern=regex` |
| Search file contents (grep) | `file_read action=grep path=<file> options.pattern=regex` |
| Search content across project | `file_search action=content path=... options.contentPattern=regex` |
| Read a file | `file_read action=read path=...` (or `head`/`range`/`get_method` for large files) |
| Check if file exists | `file_read action=exists path=...` |
| Write / create a file | `file_write action=write path=... content=...` |
| Edit a file | `file_write action=replace` or `patch` or `multi_replace` |
| Delete a file | `file_write action=write` with empty content is NOT delete — contact Will if deletion needed |
| Get class/method structure | `file_read action=structure path=<file>` |
| Read a specific method | `file_read action=get_method path=<file> options.method=methodName` |

### ⚠️ Bash cannot run Gradle either

The Claude Code container has **no `/mnt/c/` access**. The `/mnt/c` mount only exists inside
the user's own WSL instance on their machine — not in this container.

**Do not emit any `./gradlew` commands.** Builds are run manually by Will on his Windows machine.
Your job is to get the code correct; he validates with `./gradlew clean test` and
`./gradlew publishToMavenLocal` on Windows.

**All reading, writing, searching, and editing goes through the MCP tools. Bash has no role
in this project.**

---

## 0. Prerequisites & Orientation

Read before touching any file:

1. Orient yourself using MCP tools:
   ```
   file_list action=children path=C:/Users/willw/IdeaProjects/groovyfx/src/main/groovy/groovyx/javafx
   file_read action=structure path=C:/Users/willw/IdeaProjects/groovyfx/src/main/groovy/groovyx/javafx/SceneGraphBuilder.groovy options.compact=true
   ```
2. The master builder is `SceneGraphBuilder.groovy` (~1400 lines). **Never read the whole file** — use `structure`, `get_method`, and `range` for targeted lookups.
3. All edits: use `expectedHash` (from the last read of that file) on every write call.
4. Multi-step edits to the same file: use `multi_replace`, never sequential `replace`.
5. After every `patch`: re-read the affected range before the next patch (line numbers shift).
6. CRLF files (all files in this project are CRLF on Windows): use `patch` with line numbers for multi-line edits; `replace` only for single-line unique strings.
7. To search for imports or patterns **across multiple files**, use:
   ```
   file_search action=content path=C:/Users/willw/IdeaProjects/groovyfx/src options.contentPattern=YourRegex
   ```
   NOT bash grep.

---

## 1. Version Bump

**File:** `gradle.properties`

Change:
```
version=1.0.0
```
To:
```
version=1.1.0
```

No other changes to `gradle.properties`.

---

## 2. Defect Fixes

### 2.1 Remove the `groovy-swing` dependency

**Context:** `build.gradle` declares `implementation "org.apache.groovy:groovy-swing"` with a TEMP comment. The underlying reason is that `SceneGraphBuilder extends FactoryBuilderSupport`, which lives in `groovy-swing`. The real fix is a different base class, but the incremental safe fix for v1.1 is:

**Action:**
- Verify that `FactoryBuilderSupport` is the sole reason for the `groovy-swing` dependency using the MCP search tool:
  ```
  file_search action=content
    path=C:/Users/willw/IdeaProjects/groovyfx/src/main/groovy
    options.contentPattern=groovy\.swing|SwingBuilder|FactoryBuilderSupport
  ```
- If `FactoryBuilderSupport` is the only use, add a comment making this explicit and mark it as `// TODO v1.2: migrate off groovy-swing` — do NOT remove it yet (would break the build). This is a tracking fix only, not a removal.
- If there are actual `groovy.swing.*` imports outside `FactoryBuilderSupport`, list them in a new doc `docs/SWING-DEPENDENCY-AUDIT.md`.

### 2.2 PaletteView consolidation — eliminate the duplicate

There are currently **two** `PaletteView` classes:

| Location | Package | Description |
|----------|---------|-------------|
| `components/PaletteView.groovy` | `groovyx.javafx.components` | Full-featured: `BorderPane` with mode rail (Create/Explore), toolbar, TreeView with `PaletteModel` |
| `components/palette/PaletteView.groovy` | `groovyx.javafx.components.palette` | Simpler: `VBox` with `TitledPane` groups, button items |

**Decision:** The `components/PaletteView.groovy` (BorderPane version) is the canonical implementation. The `palette/PaletteView.groovy` is an older stub. **Merge any unique capabilities from the palette sub-package version into the canonical one, then delete the sub-package version.**

Steps:
1. Review both files (already read above). The `palette/PaletteView.groovy` adds:
   - `buildGroup()` returning `TitledPane` — useful alternative rendering mode.
   - `buildItemButton()` — button-based item rendering with icon loading.
   - These are worthwhile but represent a different rendering strategy (TitledPane vs TreeView).
2. Add a `renderStrategy` enum or boolean flag to the canonical `components/PaletteView.groovy` to support both TreeView (default) and TitledPane+Button rendering strategies, incorporating the logic from `palette/PaletteView`.
3. Delete `src/main/groovy/groovyx/javafx/components/palette/PaletteView.groovy`.
4. Update `PaletteViewFactory.groovy` if it imports the wrong version; ensure it uses `groovyx.javafx.components.PaletteView`.
5. Verify no other class imports `groovyx.javafx.components.palette.PaletteView`.

### 2.3 Blueprint type index — bridge to SPI-registered factories

**Problem:** `SceneGraphBuilder.defaultBlueprintTypeIndex()` hard-codes a static map of ~20 type names. Any component registered via SPI (or `registerComponentWidgets()`) is invisible to the Blueprint system. This means Blueprint cannot represent custom components, defeating its extensibility purpose.

**Action:**
1. Change `defaultBlueprintTypeIndex()` from static to instance method so it has access to the builder's registered factories.
2. Build the index dynamically by iterating the builder's registered factory map (from `FactoryBuilderSupport.getRegisteredFactories()` or equivalent) and extracting the `newInstance()` type from each factory where it is a `Node` subclass.
3. Fall back to the existing static map for any factory that does not expose a known type.
4. Make `blueprint(Closure)` an instance method (not static) so it has access to the registered factory map. Keep a static overload that creates a minimal-index Blueprint for backward compatibility.

The signature change is:
```groovy
// Add instance method (preferred)
BlueprintModule blueprint(@DelegatesTo(...) Closure cl) {
    Map<String, Class<? extends Node>> typeIndex = buildBlueprintTypeIndex()
    def b = new BlueprintRecordingBuilder(typeIndex)
    def bp = b.build(cl)
    return new BlueprintModule(blueprint: bp)
}

// Preserve static for GroovyFX.blueprint { } usage
static BlueprintModule blueprintStatic(@DelegatesTo(...) Closure cl) { ... }
```

---

## 3. SceneGraphBuilder Decomposition

**Current state:** `SceneGraphBuilder.groovy` is ~1400 lines with 56 methods, mixing:
- Builder lifecycle (`initialize`, `build`, `defer`)
- Factory registration groups (18 register* methods, ~800 lines of factory wiring)
- SPI/addon loading (`loadAddons`, `loadAddonsOnce`, `addon(...)`)
- Blueprint/module API (`compile`, `module`, `blueprint`)
- Utility methods (`rgb`, `hsb`, `subscribe`, `notify`, `isFxApplicationThread`, etc.)
- Closure delegates and attribute processors

**Goal:** Reduce `SceneGraphBuilder.groovy` to a thin coordinator (~200 lines). Move registration groups into focused mix-in trait files that the builder composes.

### 3.1 New package structure

Create: `src/main/groovy/groovyx/javafx/builder/`

Files to create:

| Trait file | Methods it contains | Approx lines |
|-----------|--------------------|----|
| `CoreRegistrations.groovy` | `registerStages`, `registerNodes`, `registerContainers` | ~120 |
| `ControlRegistrations.groovy` | `registerControls`, `registerMenus`, `registerRibbon`, `registerComponentWidgets` | ~200 |
| `VisualRegistrations.groovy` | `registerShapes`, `registerTransforms`, `registerEffects`, `registerCharts`, `registerCanvas` | ~200 |
| `MediaWebRegistrations.groovy` | `registerMedia`, `registerWeb` | ~80 |
| `AnimationRegistrations.groovy` | `registerTransition`, `registerBinding`, `registerThreading`, `registerEventHandlers` | ~120 |
| `AddonSupport.groovy` | `loadAddons`, `loadAddonsOnce`, `addon(SceneGraphAddon)`, `addon(Class)`, `register`, `registerIfAbsent` | ~60 |
| `BlueprintSupport.groovy` | `compile`, `module`, `blueprint` (instance), `buildBlueprintTypeIndex()` | ~60 |
| `UtilityMethods.groovy` | `rgb`, `hsb`, `rgba`, `subscribe`, `notify`, `isFxApplicationThread`, `submit`, `defer`, `propertyMissing`, `registerBeanFactory`, `registerComponent`, `registerComponentNode` | ~100 |

### 3.2 Trait implementation rules

Each file is a Groovy `trait`:
```groovy
package groovyx.javafx.builder

trait CoreRegistrations {
    abstract void safeRegisterFactory(String name, Factory factory)
    // ... registration methods
}
```

Because traits cannot access `FactoryBuilderSupport` methods directly unless composed with the builder, use `abstract` declarations for any inherited method they call. This keeps the trait self-contained and testable.

### 3.3 Revised SceneGraphBuilder.groovy

After decomposition, `SceneGraphBuilder.groovy` becomes:
```groovy
@Slf4j
class SceneGraphBuilder extends FactoryBuilderSupport
        implements CoreRegistrations,
                   ControlRegistrations,
                   VisualRegistrations,
                   MediaWebRegistrations,
                   AnimationRegistrations,
                   AddonSupport,
                   BlueprintSupport,
                   UtilityMethods {

    // Constants (keep here)
    static final String DELEGATE_PROPERTY_OBJECT_ID = ...
    // etc.

    // Fields
    private Scene currentScene
    private boolean initialized = false
    private boolean addonsLoaded = false

    // Static initializer
    static { enhanceClasses() }

    // Constructors (keep here)
    SceneGraphBuilder(boolean init = true) { ... }
    SceneGraphBuilder(Stage primaryStage, boolean init = true) { ... }

    // Explicit DSL entrypoints (keep here)
    @CompileStatic
    Stage primaryStage(...) { ... }

    // build() and initialize() (keep here — lifecycle is builder-core)
    Object build(Closure c) { ... }
    private void initialize() { ... }
    protected Factory resolveFactory(...) { ... }
    void changed(...) { ... }

    // Color variable setup (keep in initialize, extract helper if large)
}
```

Target: `SceneGraphBuilder.groovy` ≤ 250 lines.

### 3.4 Implementation order

Do this **incrementally**, one trait at a time, compiling and running tests after each extraction:

1. Extract `AddonSupport` trait (smallest, no factory deps) → compile → test
2. Extract `BlueprintSupport` trait → compile → test
3. Extract `UtilityMethods` trait → compile → test
4. Extract `AnimationRegistrations` → compile → test
5. Extract `MediaWebRegistrations` → compile → test
6. Extract `VisualRegistrations` → compile → test
7. Extract `ControlRegistrations` → compile → test
8. Extract `CoreRegistrations` (last — most coupled to builder internals) → compile → test
9. Final pass: `SceneGraphBuilder.groovy` should be ≤ 250 lines

**Do NOT attempt to move all methods in one pass.** Trait composition errors are subtle; incremental extraction with compile checks is essential.

---

## 4. New Components — Parity Gap Batch 1

Implement the following new components. Each requires: (a) the component class, (b) a factory class, (c) registration in `ControlRegistrations` (or a new registration trait), (d) a demo in `src/demo/groovy/demo/components/`, (e) ontology indexing (handled by post-build CI hook).

### Priority ordering for this uplift

Implement in this order (highest value first):

1. **CommandBar** — lightweight toolbar with action binding
2. **SplitButton / DropdownButton** — button with attached popup menu
3. **NumberField** — text field validated to numeric input
4. **MaskedField** — text field with input mask
5. **DataGrid** — sortable/filterable/paginated TableView wrapper
6. **CheckTreeView** — TreeView with checkboxes
7. **Breadcrumb** — navigation breadcrumb trail
8. **TagInput (ChipInput)** — multi-tag/chip entry field

For each, the specification below defines the public API. Internal implementation is at Claude Code's discretion; follow JavaFX Control/Skin architecture conventions already used in `Ribbon`, `Carousel`, and `ToggleSwitch`.

---

### 4.1 CommandBar

**File:** `src/main/groovy/groovyx/javafx/components/CommandBar.groovy`  
**Package:** `groovyx.javafx.components`  
**Extends:** `ToolBar`

```groovy
class CommandBar extends ToolBar {
    // DSL-friendly add methods
    void command(String label, Closure action)
    void command(Action action)             // uses existing Action class
    void separator()
    void spacer()                           // flexible spacer (fills remaining space)
    void toggle(String label, boolean initialState, Closure onChange)
    
    // Overflow: items that don't fit go into an overflow menu (>> button)
    boolean overflowEnabled = true
    
    // Orientation: HORIZONTAL or VERTICAL (delegates to ToolBar.orientation)
}
```

**Factory:** `CommandBarFactory.groovy` — extends `AbstractFxBeanFactory`.  
**Registration:** `registerFactory('commandBar', new CommandBarFactory())` in `ControlRegistrations`.  
**Demo:** `CommandBarDemo.groovy` showing a simple editing toolbar with undo/redo/save actions.

---

### 4.2 SplitButton

**File:** `src/main/groovy/groovyx/javafx/components/SplitButton.groovy`  
**Extends:** `Control`

```groovy
class SplitButton extends Control {
    String text
    ObjectProperty<Node> graphicProperty()
    ObservableList<MenuItem> items         // popup menu items
    ObjectProperty<EventHandler<ActionEvent>> onAction  // primary button action
    
    // Convenience DSL methods
    void item(String label, Closure action)
    void separator()
}
```

**Skin:** `SplitButtonSkin.groovy` — renders as a `HBox` containing a `Button` + a small arrow `MenuButton`. The primary button triggers `onAction`; the arrow opens the popup.  
**Factory:** `SplitButtonFactory.groovy`.  
**Registration:** `registerFactory('splitButton', new SplitButtonFactory())`.  
**Demo:** `SplitButtonDemo.groovy`.

---

### 4.3 NumberField

**File:** `src/main/groovy/groovyx/javafx/components/NumberField.groovy`  
**Extends:** `TextField`

```groovy
class NumberField extends TextField {
    // Properties
    DoubleProperty valueProperty()         // parsed numeric value (NaN if invalid)
    double getValue()
    void setValue(double v)
    
    double min = -Double.MAX_VALUE
    double max = Double.MAX_VALUE
    int decimalPlaces = -1                 // -1 = unrestricted
    boolean allowNegative = true
    
    // Fires when value changes to a valid number
    ObjectProperty<ChangeListener<Number>> onValueChanged
    
    // CSS pseudo-class :invalid applied when text is not a valid number
}
```

**Implementation notes:** Override `replaceText` / `replaceSelection` to filter non-numeric input. Apply `:invalid` pseudo-class via `PseudoClass`.  
**Factory:** `NumberFieldFactory.groovy`.  
**Registration:** `registerFactory('numberField', new NumberFieldFactory())`.

---

### 4.4 MaskedField

**File:** `src/main/groovy/groovyx/javafx/components/MaskedField.groovy`  
**Extends:** `TextField`

```groovy
class MaskedField extends TextField {
    // Mask characters:
    //   # = digit
    //   A = letter
    //   * = any character
    //   everything else = literal (auto-inserted)
    String mask = ""                       // e.g. "##/##/####" for date
    String placeholder = '_'              // shown for unfilled positions
    
    StringProperty rawValueProperty()     // value without literals
    String getRawValue()
    
    boolean complete                       // true when all mask positions filled
}
```

**Factory:** `MaskedFieldFactory.groovy`.  
**Registration:** `registerFactory('maskedField', new MaskedFieldFactory())`.

---

### 4.5 DataGrid

**File:** `src/main/groovy/groovyx/javafx/components/DataGrid.groovy`  
**Extends:** `Control`

```groovy
class DataGrid<T> extends Control {
    // Data
    ObservableList<T> items
    ObservableList<DataColumn<T>> columns
    
    // Pagination
    boolean paginated = false
    int pageSize = 20
    IntegerProperty currentPage
    ReadOnlyIntegerProperty totalPages
    
    // Sorting (delegates to TableView internals)
    boolean sortable = true
    
    // Filtering
    ObjectProperty<Predicate<T>> filterProperty
    void setFilter(Predicate<T> p)
    
    // Selection
    TableView.TableViewSelectionModel<T> getSelectionModel()
    
    // DSL column building
    DataColumn<T> column(String header, Callback<T,?> valueExtractor)
    DataColumn<T> column(Map attrs)        // header:, property:, width:, sortable:, etc.
}

class DataColumn<T> {
    String header
    double prefWidth = 100
    boolean sortable = true
    boolean resizable = true
    Callback<TableColumn.CellDataFeatures<T,?>, ObservableValue<?>> cellValueFactory
    Callback<TableColumn<T,?>, TableCell<T,?>> cellFactory   // optional custom cell
}
```

**Skin:** `DataGridSkin.groovy` — wraps a `TableView` + optional `Pagination` control. Filtering pipes through a `FilteredList`. Sorting is handled by `SortedList` bound to `TableView.comparatorProperty`.  
**Factory:** `DataGridFactory.groovy`.  
**Registration:** `registerFactory('dataGrid', new DataGridFactory())`.  
**Demo:** `DataGridDemo.groovy` with 100 rows, filtering, sorting, and pagination.

---

### 4.6 CheckTreeView

**File:** `src/main/groovy/groovyx/javafx/components/CheckTreeView.groovy`  
**Extends:** `Control`

```groovy
class CheckTreeView<T> extends Control {
    ObjectProperty<CheckTreeItem<T>> rootProperty
    CheckTreeItem<T> getRoot()
    void setRoot(CheckTreeItem<T> r)
    boolean showRoot = false
    
    ObservableList<CheckTreeItem<T>> getCheckedItems()   // all checked leaves
    ObservableList<CheckTreeItem<T>> getIndeterminateItems()
    
    // Propagation: checking a parent checks all children; partial = indeterminate
    boolean propagateDown = true
    boolean propagateUp = true
    
    // Event
    ObjectProperty<EventHandler<CheckTreeView.CheckChangedEvent<T>>> onCheckChanged
}

class CheckTreeItem<T> extends TreeItem<T> {
    BooleanProperty selectedProperty()
    BooleanProperty indeterminateProperty()
    static <T> CheckTreeItem<T> of(T value)
    static <T> CheckTreeItem<T> of(T value, CheckTreeItem<T>... children)
}
```

**Skin:** `CheckTreeViewSkin.groovy` — delegates to a standard `TreeView` with a custom cell factory that prepends a `CheckBox` to each cell. State propagation is handled in `CheckTreeItem`.  
**Factory:** `CheckTreeViewFactory.groovy`.  
**Registration:** `registerFactory('checkTreeView', new CheckTreeViewFactory())`.

---

### 4.7 Breadcrumb

**File:** `src/main/groovy/groovyx/javafx/components/Breadcrumb.groovy`  
**Extends:** `Control`

```groovy
class Breadcrumb extends Control {
    ObservableList<BreadcrumbItem> items
    
    // Fires when a crumb is clicked (not the last one)
    ObjectProperty<EventHandler<Breadcrumb.CrumbEvent>> onCrumbSelected
    
    // Overflow: when items overflow width, collapse middle items into "..." popup
    boolean overflowEnabled = true
    
    // DSL
    void crumb(String label)
    void crumb(String label, Object data)  // data passed in CrumbEvent
    void crumb(String label, Node graphic, Object data)
    
    // Navigate: replaces items[0..index] keeping [0..index]
    void navigateTo(int index)
}

class BreadcrumbItem {
    String label
    Node graphic
    Object data
}
```

**Skin:** `BreadcrumbSkin.groovy` — renders as an `HBox` of labels/buttons with separator arrows. Last item is non-clickable (current location). Items beyond available width collapse into a `MenuButton` showing the hidden crumbs.  
**Factory:** `BreadcrumbFactory.groovy`.  
**Registration:** `registerFactory('breadcrumb', new BreadcrumbFactory())`.

---

### 4.8 TagInput (ChipInput)

**File:** `src/main/groovy/groovyx/javafx/components/TagInput.groovy`  
**Extends:** `Control`

```groovy
class TagInput extends Control {
    ObservableList<String> tags
    
    String placeholder = "Add tag..."
    int maxTags = Integer.MAX_VALUE
    boolean allowDuplicates = false
    
    // Optional: autocomplete suggestions
    ObservableList<String> suggestions
    
    // Fired when tags list changes
    ObjectProperty<ChangeListener<ObservableList<String>>> onTagsChanged
    
    // DSL
    void tag(String value)
    void tags(String... values)
}
```

**Skin:** `TagInputSkin.groovy` — `FlowPane` of chip `Label` nodes (each with an × remove button) plus a `TextField` at the end. Press Enter or comma to commit a new tag.  
**Factory:** `TagInputFactory.groovy`.  
**Registration:** `registerFactory('tagInput', new TagInputFactory())`.

---

## 5. Reactive Store API

The README claims "Reactive State Management (Store API)" is complete, but no `Store` class was found in the source. Either implement it or correct the README.

**If implementing:** Create `src/main/groovy/groovyx/javafx/state/Store.groovy`:

```groovy
class Store<S> {
    // Immutable state held as an ObservableObjectValue
    private final SimpleObjectProperty<S> state
    
    // Reducers: named functions (String action -> S newState)
    private final Map<String, Closure<S>> reducers = [:]
    
    Store(S initialState) { state = new SimpleObjectProperty<>(initialState) }
    
    ReadOnlyObjectProperty<S> stateProperty()
    S getState()
    
    void addReducer(String actionName, Closure<S> reducer)
    void dispatch(String actionName, Object payload = null)
    
    // Derived view: memoized selector
    <V> ObservableValue<V> select(Closure<V> selector)
    
    // Subscription (uses JavaFX 25 Subscription API)
    Subscription subscribe(Closure<S> listener)
}
```

Register `store` in `ControlRegistrations` (it's a logical unit, not a visual widget — register as a plain factory returning a `Store` instance).

**If not implementing this cycle:** Remove the claim from `Groovyfx-README.md` and add it to the roadmap section.

---

## 6. Update README and Documentation

After completing the above:

1. Update `Groovyfx-README.md`:
   - Status: `v1.1.0`
   - Completed section: add CommandBar, SplitButton, NumberField, MaskedField, DataGrid, CheckTreeView, Breadcrumb, TagInput, SceneGraphBuilder decomposition, PaletteView consolidation.
   - Remove Store API from Completed if not implemented; keep in Planned.
   - Known limitations section: document `groovy-swing` dependency and its root cause.

2. Update `claude.md` (project root) component inventory learning — reflect new v1.1 components.

---

## 7. Ontology Re-indexing (Post-Build)

After all source changes are complete and tests pass, re-index the ontology:

```
context_write scope=ontology type=node action=index-dir
  dirPath=C:/Users/willw/IdeaProjects/groovyfx/src/main/groovy/groovyx/javafx
  pattern=\\.groovy$
  recursive=true
  clusterOverride=groovyfx-main
  clearExisting=true
```

And the new builder sub-package:
```
context_write scope=ontology type=node action=index-dir
  dirPath=C:/Users/willw/IdeaProjects/groovyfx/src/main/groovy/groovyx/javafx/builder
  pattern=\\.groovy$
  clusterOverride=groovyfx-builder
```

---

## 8. Validation Checklist

Before declaring the work complete:

- [ ] Code compiles — Will runs `./gradlew clean test` on Windows and confirms all tests green
- [ ] Jar builds — Will runs `./gradlew jar` on Windows
- [ ] No `@CompileStatic` errors visible in source (check annotations on new components)
- [ ] `SceneGraphBuilder.groovy` ≤ 250 lines
- [ ] No duplicate `PaletteView` classes — verify with:
  `file_search action=name path=C:/Users/willw/IdeaProjects/groovyfx/src options.filePattern=PaletteView\.groovy`
- [ ] All 8 new components have at least one demo file
- [ ] `gradle.properties` shows `version=1.1.0`
- [ ] Will runs `./gradlew publishToMavenLocal` on Windows and confirms `groovyfx-ng-1.1.0.jar` in `~/.m2`

---

## 9. What NOT to do in this pass

- Do **not** remove the `groovy-swing` dependency (requires migrating off `FactoryBuilderSupport`; planned for v1.2).
- Do **not** implement VirtualFlow/lazy rendering (complex; planned for v1.2).
- Do **not** implement the Design Token / CSS custom property system (requires CSS tooling decisions; planned for v1.2).
- Do **not** add JPMS `exports` for the new `builder` package yet — wait until the module boundary is stable.
- Do **not** change `FactoryBuilderSupport.getRegisteredFactories()` API — use whatever method it exposes to iterate factories.

---

## 10. Key File Locations Quick Reference

```
Project root:        C:/Users/willw/IdeaProjects/groovyfx/
gradle.properties:   (root) — version bump here
build.gradle:        (root) — dependency declarations
SceneGraphBuilder:   src/main/groovy/groovyx/javafx/SceneGraphBuilder.groovy
New traits dir:      src/main/groovy/groovyx/javafx/builder/     (create new)
Components dir:      src/main/groovy/groovyx/javafx/components/
Factory dir:         src/main/groovy/groovyx/javafx/factory/
PaletteView (keep):  src/main/groovy/groovyx/javafx/components/PaletteView.groovy
PaletteView (del):   src/main/groovy/groovyx/javafx/components/palette/PaletteView.groovy
PaletteViewFactory:  src/main/groovy/groovyx/javafx/factory/PaletteViewFactory.groovy
Module info:         src/module-info/java/module-info.java
Demo dir:            src/demo/groovy/demo/components/
claude.md:           (root) — update after completion
```
