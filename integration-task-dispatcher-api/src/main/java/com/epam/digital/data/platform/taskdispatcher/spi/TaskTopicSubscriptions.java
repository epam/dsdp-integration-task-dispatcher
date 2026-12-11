/*
 * Copyright 2026 EPAM Systems.
 *
 * Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file except
 * in compliance with the License. You may obtain a copy of the License at
 *
 * https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software distributed under the License
 * is distributed on an "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express
 * or implied. See the License for the specific language governing permissions and limitations under
 * the License.
 */

package com.epam.digital.data.platform.taskdispatcher.spi;

import java.util.List;

/**
 * The config-driven topic list used by the dispatcher: {@code
 * camunda-external-task-worker-starter}'s {@code @ExternalTaskSubscription} binds one
 * topic per annotated class, resolved at compile time -- no N-topics-from-config
 * mechanism. This interface is the override point a country uses to supply its own topic
 * list (e.g. the deployment's four topic -> route mappings) without any new Java class per topic.
 *
 * <p>See {@code TaskRouteDispatcherRunner} in {@code -core} for how this is consumed:
 * it subscribes programmatically against the raw Camunda external-task client, bypassing
 * the annotation mechanism entirely.
 */
public interface TaskTopicSubscriptions {

  List<String> getTopics();
}
