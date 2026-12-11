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

package com.epam.digital.data.platform.taskdispatcher.config;

import com.epam.digital.data.platform.taskdispatcher.spi.TaskRouteProvider;
import java.util.LinkedHashMap;
import java.util.Map;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * OSS default {@link TaskRouteProvider}: the topic -> outbound-route-name map comes straight
 * out of config ({@code integration-task-dispatcher.task-routes}), same "values.yaml entry,
 * not a new Java class" story as {@link ConfiguredTaskTopicSubscriptions}. No Camel, no route
 * content, no filesystem loading -- there is nothing here to load at startup.
 */
@Getter
@Setter
@ConfigurationProperties(prefix = "integration-task-dispatcher")
public class ConfiguredTaskRouteProvider implements TaskRouteProvider {

  private Map<String, String> taskRoutes = new LinkedHashMap<>();

  @Override
  public Map<String, String> getTaskRoutes() {
    return taskRoutes;
  }
}
