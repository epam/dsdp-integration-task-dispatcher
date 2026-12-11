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

import com.epam.digital.data.platform.taskdispatcher.spi.TaskTopicSubscriptions;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;

/**
 * OSS default: reads the topic list straight out of config
 * ({@code integration-task-dispatcher.topics}, a plain comma-separated list), so a country
 * adds a new topic by changing a config value -- a Helm {@code values.yaml} entry, not a
 * new Java class. A country may instead override {@link TaskTopicSubscriptions} with a
 * bean if it needs to compute the list dynamically.
 */
public class ConfiguredTaskTopicSubscriptions implements TaskTopicSubscriptions {

  @Value("#{'${integration-task-dispatcher.topics:}'.split(',')}")
  private List<String> topics;

  @Override
  public List<String> getTopics() {
    return topics.stream().map(String::trim).filter(t -> !t.isEmpty()).toList();
  }
}
