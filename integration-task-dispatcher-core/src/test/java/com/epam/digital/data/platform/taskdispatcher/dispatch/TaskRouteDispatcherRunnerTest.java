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

import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.epam.digital.data.platform.taskdispatcher.spi.TaskTopicSubscriptions;
import com.epam.digital.data.platform.taskworker.auth.provider.KeycloakAuthProvider;
import java.util.List;
import java.util.function.Consumer;
import org.camunda.bpm.client.ExternalTaskClient;
import org.camunda.bpm.client.ExternalTaskClientBuilder;
import org.camunda.bpm.client.topic.TopicSubscriptionBuilder;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class TaskRouteDispatcherRunnerTest {

  @Mock
  private TaskTopicSubscriptions topicSubscriptions;

  @Mock
  private TaskRouteDispatcher dispatcher;

  @Mock
  private ObjectProvider<KeycloakAuthProvider> authProvider;

  @Mock
  private KeycloakAuthProvider keycloakAuthProvider;

  @Mock
  private ExternalTaskClientBuilder clientBuilder;

  @Mock
  private ExternalTaskClient client;

  @Mock
  private TopicSubscriptionBuilder subscriptionBuilder;

  @Test
  void subscribesToEachConfiguredTopic() {
    when(topicSubscriptions.getTopics()).thenReturn(List.of("topic-a", "topic-b"));
    when(clientBuilder.baseUrl(anyString())).thenReturn(clientBuilder);
    when(clientBuilder.asyncResponseTimeout(anyLong())).thenReturn(clientBuilder);
    when(clientBuilder.build()).thenReturn(client);
    when(client.subscribe(anyString())).thenReturn(subscriptionBuilder);
    when(subscriptionBuilder.lockDuration(anyLong())).thenReturn(subscriptionBuilder);
    when(subscriptionBuilder.handler(dispatcher)).thenReturn(subscriptionBuilder);

    TaskRouteDispatcherRunner runner = new TaskRouteDispatcherRunner(topicSubscriptions, dispatcher, authProvider);
    ReflectionTestUtils.setField(runner, "camundaBaseUrl", "http://camunda.local");
    ReflectionTestUtils.setField(runner, "lockDuration", 20_000L);

    try (MockedStatic<ExternalTaskClient> staticClient = mockStatic(ExternalTaskClient.class)) {
      staticClient.when(ExternalTaskClient::create).thenReturn(clientBuilder);

      runner.subscribeAll();
    }

    verify(clientBuilder).baseUrl("http://camunda.local");
    verify(clientBuilder).asyncResponseTimeout(10_000);
    verify(client).subscribe("topic-a");
    verify(client).subscribe("topic-b");
    verify(subscriptionBuilder, org.mockito.Mockito.times(2)).lockDuration(20_000L);
    verify(subscriptionBuilder, org.mockito.Mockito.times(2)).handler(dispatcher);
    verify(subscriptionBuilder, org.mockito.Mockito.times(2)).open();
  }

  @Test
  void subscribesToNothingWhenNoTopicsConfigured() {
    when(topicSubscriptions.getTopics()).thenReturn(List.of());
    when(clientBuilder.baseUrl(anyString())).thenReturn(clientBuilder);
    when(clientBuilder.asyncResponseTimeout(anyLong())).thenReturn(clientBuilder);
    when(clientBuilder.build()).thenReturn(client);

    TaskRouteDispatcherRunner runner = new TaskRouteDispatcherRunner(topicSubscriptions, dispatcher, authProvider);
    ReflectionTestUtils.setField(runner, "camundaBaseUrl", "http://camunda.local");
    ReflectionTestUtils.setField(runner, "lockDuration", 20_000L);

    try (MockedStatic<ExternalTaskClient> staticClient = mockStatic(ExternalTaskClient.class)) {
      staticClient.when(ExternalTaskClient::create).thenReturn(clientBuilder);

      runner.subscribeAll();
    }

    verify(client, never()).subscribe(anyString());
  }

  @Test
  @SuppressWarnings("unchecked")
  void addsKeycloakInterceptorWhenSystemUserAuthIsConfigured() {
    when(topicSubscriptions.getTopics()).thenReturn(List.of());
    when(clientBuilder.baseUrl(anyString())).thenReturn(clientBuilder);
    when(clientBuilder.asyncResponseTimeout(anyLong())).thenReturn(clientBuilder);
    when(clientBuilder.build()).thenReturn(client);
    doAnswer(invocation -> {
      invocation.<Consumer<KeycloakAuthProvider>>getArgument(0).accept(keycloakAuthProvider);
      return null;
    }).when(authProvider).ifAvailable(any());

    TaskRouteDispatcherRunner runner = new TaskRouteDispatcherRunner(topicSubscriptions, dispatcher, authProvider);
    ReflectionTestUtils.setField(runner, "camundaBaseUrl", "http://camunda.local");
    ReflectionTestUtils.setField(runner, "lockDuration", 20_000L);

    try (MockedStatic<ExternalTaskClient> staticClient = mockStatic(ExternalTaskClient.class)) {
      staticClient.when(ExternalTaskClient::create).thenReturn(clientBuilder);

      runner.subscribeAll();
    }

    verify(clientBuilder).addInterceptor(keycloakAuthProvider);
  }
}
