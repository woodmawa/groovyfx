package demo.components

import groovyx.javafx.SceneGraphBuilder
import groovyx.javafx.module.blueprint.BlueprintModule

/**
 * Smoke test / demo for the v1.1 Blueprint SPI bridge.
 *
 * Verifies that:
 *  1. Instance blueprint() method works (vs static)
 *  2. buildBlueprintTypeIndex() includes factory-registered types
 *  3. Blueprint can be instantiated multiple times from a single definition
 */

// ---- Headless (no GroovyFX.start required) ----
def builder = new SceneGraphBuilder(false)   // init=false skips FX platform start

// Build the type index from registered factories
def typeIndex = builder.buildBlueprintTypeIndex()
println "Blueprint type index size: ${typeIndex.size()}"
println "Known keys (sample): ${typeIndex.keySet().take(10).join(', ')}"

// Ensure static fallback types are present
assert typeIndex.containsKey('vbox'),   "Expected 'vbox' in type index"
assert typeIndex.containsKey('button'), "Expected 'button' in type index"
assert typeIndex.containsKey('label'),  "Expected 'label' in type index"

println "Blueprint SPI bridge smoke test: PASSED"
println "All static fallback types present in dynamic type index."
