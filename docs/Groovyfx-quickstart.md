# GroovyFX Quickstart

This quickstart shows how to create and run a **minimal GroovyFX application**
using modern JavaFX (OpenJFX 27), Groovy 6, and Java 27.

---

## Prerequisites

- **Java:** 27 or later
- **Groovy:** 6.x
- **JavaFX:** 27.x

This version is not on Maven Central yet, so install it into your local Maven repository first.
In a clone of GroovyFX, run:

```bash
./gradlew publishToMavenLocal
```

---

## Create a Gradle project

### 1. Create a new Gradle project

```bash
gradle init --type groovy-application
cd your-project
```

### 2. Add JavaFX and GroovyFX dependencies

Edit `build.gradle`:

```groovy
plugins {
    id 'groovy'
    id 'application'
    id 'org.openjfx.javafxplugin' version '0.1.0'
}

repositories {
    mavenLocal()
    mavenCentral()
}

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(27)
    }
}

javafx {
    version = '27.0.1.1'
    modules = ['javafx.controls', 'javafx.fxml']
}

dependencies {
    implementation platform("org.apache.groovy:groovy-bom:6.0.2")
    implementation "org.apache.groovy:groovy"

    implementation "io.github.woodmawa:groovyfx:1.3.0"
}

application {
    mainClass = 'demo.Main'
    applicationDefaultJvmArgs = ['--enable-native-access=ALL-UNNAMED']
}
```

The JavaFX plugin picks the right libraries for your platform. `WebView` and `HTMLEditor` need the
`javafx.web` module and some extra setup on JDK 27: see
[Getting Started](../src/docs/asciidoc/getting_started.adoc).

---

### 3. Create a GroovyFX application

`src/main/groovy/demo/Main.groovy`:

```groovy
package demo

import groovyx.javafx.GroovyFX

class Main {

    static void main(String[] args) {
        GroovyFX.start {
            stage(
                title: 'GroovyFX Quickstart',
                width: 400,
                height: 300,
                visible: true
            ) {
                scene {
                    vbox(spacing: 10, padding: 20) {
                        label('Hello GroovyFX')
                        button('Click me', onAction: {
                            println 'Button clicked'
                        })
                    }
                }
            }
        }
    }
}
```

### 4. Run the application

```bash
./gradlew run
```

---

## Notes on the DSL

- Item-based controls use **attributes**, not nested nodes:

```groovy
listView(items: ['A', 'B', 'C'])
comboBox(items: ['X', 'Y'])
```

- Single-content controls accept exactly one Node:

```groovy
scrollPane {
    label('Scrollable content')
}
```

- Container semantics (tabs/items/panes) are handled automatically by GroovyFX.

---

## Next steps

- Read [GroovyFX DSL Patterns](Groovyfx-dsl-patterns.md) for supported DSL conventions
- Explore container layouts (BorderPane, GridPane, TabPane)
- Browse the demos in `src/demo/groovy` for real-world usage

---

Happy hacking with GroovyFX!
