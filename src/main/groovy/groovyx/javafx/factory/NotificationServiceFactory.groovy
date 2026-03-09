/*
 * SPDX-License-Identifier: Apache-2.0
 *
 * Copyright 2011-2025 the original author or authors.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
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
package groovyx.javafx.factory

import groovyx.javafx.components.NotificationService
import javafx.stage.Stage
import javafx.util.Duration

/**
 * Factory for {@link NotificationService} — returns the static service class so callers
 * can invoke {@code notificationService.show(stage, "msg")} from within a builder block.
 *
 * <pre>{@code
 * def ns = notificationService()
 * ns.show(primaryStage, "Saved!", Duration.seconds(2))
 * }</pre>
 */
class NotificationServiceFactory extends AbstractFactory {

    @Override
    Object newInstance(FactoryBuilderSupport builder, Object name, Object value, Map attributes) {
        if (attributes.containsKey('show')) {
            def args = attributes.remove('show') as List
            if (args?.size() >= 2) {
                Stage owner = args[0] as Stage
                String message = args[1] as String
                Duration duration = args.size() > 2 ? args[2] as Duration : Duration.seconds(3)
                NotificationService.show(owner, message, duration)
            }
        }
        return NotificationService
    }

    @Override
    boolean isLeaf() { true }
}
