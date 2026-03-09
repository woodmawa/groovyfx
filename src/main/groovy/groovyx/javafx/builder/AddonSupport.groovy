/*
 * SPDX-License-Identifier: Apache-2.0
 *
 * Copyright 2011-2021 the original author or authors.
 *
 * Licensed under the Apache License, Version 2.0 (the "License")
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
package groovyx.javafx.builder

import groovy.util.Factory
import groovy.util.logging.Slf4j
import groovyx.javafx.spi.SceneGraphAddon

/**
 * Trait providing SPI addon loading and manual addon/factory registration for SceneGraphBuilder.
 */
@Slf4j
trait AddonSupport {

    private static final String DISABLE_ADDONS_PROP = 'groovyfx.disableAddons'

    // Provided by SceneGraphBuilder — used to guard against premature addon loading
    abstract boolean isInitialized()
    // Provided by FactoryBuilderSupport
    abstract void registerFactory(String name, Factory factory)
    abstract Map getFactories()

    private void loadAddons() {
        try {
            def cl = Thread.currentThread().contextClassLoader ?: this.class.classLoader
            def loader = ServiceLoader.load(SceneGraphAddon, cl)
            for (SceneGraphAddon addon : loader) {
                try {
                    addon.apply(this)
                    log.info("Loaded SceneGraphAddon ${addon.class.name}")
                } catch (Throwable t) {
                    log.warn("Failed to apply SceneGraphAddon ${addon?.class?.name}", t)
                }
            }
        } catch (ServiceConfigurationError sce) {
            log.warn("Failed to discover SceneGraphAddon providers: ${sce.message}")
        } catch (Throwable t) {
            log.warn("Unexpected failure loading SceneGraphAddons: ${t.message}")
        }
    }

    void loadAddonsOnce(boolean addonsAlreadyLoaded, Closure markLoaded) {
        if (!isInitialized()) {
            throw new IllegalStateException("Addons loaded before SceneGraphBuilder initialization")
        }
        if (addonsAlreadyLoaded) return
        markLoaded.call()

        if (Boolean.getBoolean(DISABLE_ADDONS_PROP)) {
            log.info("SceneGraphAddon loading disabled via -D${DISABLE_ADDONS_PROP}=true")
            return
        }
        loadAddons()
    }

    /** Manually apply an addon to this builder instance. */
    void addon(SceneGraphAddon addon) { addon.apply(this) }

    /** Manually apply an addon by class. */
    void addon(Class<? extends SceneGraphAddon> addonClass) {
        addonClass.getDeclaredConstructor().newInstance().apply(this)
    }

    /** Manually register a factory by name. */
    void register(String name, Factory factory) { registerFactory(name, factory) }

    void registerIfAbsent(String name, Factory factory) {
        if (getFactories()?.containsKey(name)) {
            log.warn("Factory '${name}' already registered; skipping ${factory.class.name}")
            return
        }
        registerFactory(name, factory)
    }
}
