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

import com.epam.digital.data.platform.taskdispatcher.dispatch.TaskRouteDispatcher;
import com.epam.digital.data.platform.taskworker.rabbitmq.RabbitMqExternalTaskListener;
import com.epam.digital.data.platform.taskworker.rabbitmq.config.RabbitMqConsumerProperties;
import com.epam.digital.data.platform.taskworker.tracing.client.TracingExternalTaskClientBuilder;
import com.epam.digital.data.platform.taskworker.tracing.client.TracingExternalTaskService;
import java.util.LinkedHashMap;
import java.util.Map;
import org.camunda.bpm.client.task.ExternalTaskHandler;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

/**
 * RabbitMQ task transport, the one the reference implementation runs on: the engine
 * publishes external tasks to an exchange and the worker consumes one queue per topic.
 *
 * <p>The starter's own listener picks its handlers by {@code @ExternalTaskSubscription}, i.e.
 * one annotated class per topic. The dispatcher has a single config-driven handler, so this
 * {@link Primary} listener maps every topic configured under
 * {@code external-task.rabbitmq.topics} to {@link TaskRouteDispatcher} instead; the starter's
 * container then consumes the queues of those same topics.
 */
@Configuration
@ConditionalOnProperty(prefix = "external-task.rabbitmq", name = "enabled", havingValue = "true")
public class DispatcherRabbitMqConfig {

  @Bean
  @Primary
  public RabbitMqExternalTaskListener dispatcherRabbitMqExternalTaskListener(
      RabbitMqConsumerProperties properties,
      TaskRouteDispatcher dispatcher,
      TracingExternalTaskService externalTaskService,
      JacksonJsonMessageConverter converter,
      @Value("${camunda.bpm.client.lock-duration:20000}") long lockDurationMs,
      TracingExternalTaskClientBuilder clientBuilder) {
    Map<String, ExternalTaskHandler> handlersByTopic = new LinkedHashMap<>();
    properties.getTopics().forEach(topic -> handlersByTopic.put(topic.getTopicName(), dispatcher));
    return new RabbitMqExternalTaskListener(
        handlersByTopic, externalTaskService, converter, lockDurationMs,
        clientBuilder.getTypedValues());
  }
}
