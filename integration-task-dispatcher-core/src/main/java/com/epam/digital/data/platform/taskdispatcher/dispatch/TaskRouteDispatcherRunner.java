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

package com.epam.digital.data.platform.taskdispatcher.dispatch;

import com.epam.digital.data.platform.taskdispatcher.spi.TaskTopicSubscriptions;
import com.epam.digital.data.platform.taskworker.auth.provider.KeycloakAuthProvider;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.camunda.bpm.client.ExternalTaskClient;
import org.camunda.bpm.client.ExternalTaskClientBuilder;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * {@code camunda-external-task-worker-starter}'s {@code @ExternalTaskSubscription} binds
 * one topic per annotated class, resolved at compile time -- no config-driven,
 * N-topics-from-a-list mechanism exists there. The fix doesn't need a change to that
 * starter: the raw {@code ExternalTaskClient} (the library the starter itself wraps) already
 * supports subscribing the same handler to an arbitrary, runtime-determined list of topics --
 * {@code client.subscribe(topic).handler(dispatcher).open()}, called once per configured
 * topic in a loop.
 *
 * <p>This polling transport is off when {@code external-task.rabbitmq.enabled=true}: tasks then
 * arrive through the RabbitMQ listener ({@code DispatcherRabbitMqConfig}), exactly like the
 * reference implementation, which runs with {@code disable-auto-fetching}. When the
 * starter provides a {@link KeycloakAuthProvider} (system-user Keycloak client configured),
 * every Camunda REST request carries its {@code X-Access-Token}.
 */
@Slf4j
@Component
@ConditionalOnProperty(prefix = "external-task.rabbitmq", name = "enabled", havingValue = "false", matchIfMissing = true)
@RequiredArgsConstructor
public class TaskRouteDispatcherRunner {

  @Value("${camunda.bpm.client.base-url}")
  private String camundaBaseUrl;

  @Value("${camunda.bpm.client.lock-duration:30000}")
  private long lockDuration;

  private final TaskTopicSubscriptions topicSubscriptions;
  private final TaskRouteDispatcher dispatcher;
  private final ObjectProvider<KeycloakAuthProvider> authProvider;

  @EventListener(ApplicationReadyEvent.class)
  public void subscribeAll() {
    ExternalTaskClientBuilder clientBuilder = ExternalTaskClient.create()
        .baseUrl(camundaBaseUrl)
        .asyncResponseTimeout(10_000);
    authProvider.ifAvailable(clientBuilder::addInterceptor);
    ExternalTaskClient client = clientBuilder.build();

    for (String topic : topicSubscriptions.getTopics()) {
      client.subscribe(topic)
          .lockDuration(lockDuration)
          .handler(dispatcher)
          .open();
      log.info("Subscribed to topic: {}", topic);
    }

    log.info("integration-task-dispatcher subscribed to {} topic(s), config-driven, zero per-topic Java classes",
        topicSubscriptions.getTopics().size());
  }
}
