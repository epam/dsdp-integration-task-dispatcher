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


package com.epam.digital.data.platform.taskdispatcher.rabbitmq;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.epam.digital.data.platform.taskdispatcher.dispatch.TaskRouteDispatcher;
import com.epam.digital.data.platform.taskworker.rabbitmq.config.RabbitMqConsumerProperties;
import com.epam.digital.data.platform.taskworker.rabbitmq.config.RabbitMqConsumerProperties.TopicConfig;
import com.epam.digital.data.platform.taskworker.tracing.client.TracingExternalTaskClientBuilder;
import com.epam.digital.data.platform.taskworker.tracing.client.TracingExternalTaskService;
import java.util.List;
import java.util.Map;
import org.camunda.bpm.client.task.ExternalTaskHandler;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.test.util.ReflectionTestUtils;

class DispatcherRabbitMqConfigTest {

  @Test
  void shouldRouteEveryConfiguredTopicToTheDispatcher() {
    var properties = new RabbitMqConsumerProperties();
    properties.setTopics(List.of(topic("topic-a"), topic("topic-b")));
    var dispatcher = mock(TaskRouteDispatcher.class);
    var builder = mock(TracingExternalTaskClientBuilder.class);
    when(builder.getTypedValues()).thenReturn(null);

    var listener = new DispatcherRabbitMqConfig().dispatcherRabbitMqExternalTaskListener(
        properties, dispatcher, mock(TracingExternalTaskService.class),
        mock(JacksonJsonMessageConverter.class), 30_000L, builder);

    @SuppressWarnings("unchecked")
    var handlers = (Map<String, ExternalTaskHandler>) ReflectionTestUtils.getField(listener, "handlers");
    assertThat(handlers).containsOnlyKeys("topic-a", "topic-b");
    assertThat(handlers.values()).containsOnly(dispatcher);
  }

  private static TopicConfig topic(String name) {
    var topic = new TopicConfig();
    topic.setTopicName(name);
    return topic;
  }
}
