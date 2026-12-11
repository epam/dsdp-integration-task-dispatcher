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

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import com.epam.digital.data.platform.gateway.outbound.spi.OutboundRouteInvoker;
import com.epam.digital.data.platform.storage.context.service.ApplicationContextService;
import com.epam.digital.data.platform.taskdispatcher.spi.TaskContextEnricher;
import com.epam.digital.data.platform.taskdispatcher.spi.TaskRouteProvider;
import io.micrometer.observation.ObservationRegistry;
import java.util.HashMap;
import java.util.Map;
import org.camunda.bpm.client.task.ExternalTask;
import org.camunda.bpm.client.task.ExternalTaskService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class TaskRouteDispatcherTest {

  @Mock
  private ApplicationContextService applicationContextService;

  @Mock
  private ApplicationContextService.Service varsService;

  @Mock
  private TaskRouteProvider routeProvider;

  @Mock
  private TaskContextEnricher contextEnricher;

  @Mock
  private OutboundRouteInvoker outboundRouteInvoker;

  @Mock
  private ExternalTask externalTask;

  @Mock
  private ExternalTaskService externalTaskService;

  private TaskRouteDispatcher dispatcher;

  @BeforeEach
  void setUp() {
    lenient().when(applicationContextService.vars()).thenReturn(varsService);
    dispatcher = new TaskRouteDispatcher(
        applicationContextService, ObservationRegistry.NOOP,
        routeProvider, contextEnricher, outboundRouteInvoker);
  }

  @Test
  void completesTaskWhenRouteInvocationSucceedsAndReturnsAMap() {
    Map<String, Object> variables = Map.of("applicationId", "app-1");
    Map<String, Object> outcome = Map.of("status", "ok");
    when(externalTask.getId()).thenReturn("task-1");
    when(externalTask.getTopicName()).thenReturn("demo-topic");
    when(externalTask.getProcessInstanceId()).thenReturn("proc-1");
    when(externalTask.getActivityId()).thenReturn("activity-1");
    when(externalTask.getAllVariables()).thenReturn(variables);
    when(routeProvider.getTaskRoutes()).thenReturn(Map.of("demo-topic", "demo-submit"));
    when(contextEnricher.enrich(eq("demo-topic"), any())).thenAnswer(inv -> inv.getArgument(1));
    when(outboundRouteInvoker.invoke(eq("demo-submit"), any())).thenReturn(outcome);

    dispatcher.execute(externalTask, externalTaskService);

    verify(externalTaskService).complete(externalTask, outcome, Map.of());
    verify(varsService).put("proc-1", "activity-1_result", outcome);
  }

  @Test
  void passesTheEnrichedCtxToTheOutboundInvoker() {
    when(externalTask.getId()).thenReturn("task-5");
    when(externalTask.getTopicName()).thenReturn("demo-topic");
    when(externalTask.getProcessInstanceId()).thenReturn("proc-5");
    when(externalTask.getActivityId()).thenReturn("activity-5");
    when(externalTask.getAllVariables()).thenReturn(Map.of());
    when(routeProvider.getTaskRoutes()).thenReturn(Map.of("demo-topic", "demo-submit"));
    Map<String, Object> enriched = Map.of("applicationId", "proc-5", "Applicant-Context", "abc");
    when(contextEnricher.enrich(eq("demo-topic"), any())).thenReturn(enriched);
    when(outboundRouteInvoker.invoke(any(), any())).thenReturn(Map.of());

    dispatcher.execute(externalTask, externalTaskService);

    ArgumentCaptor<Map<String, Object>> ctxCaptor = ArgumentCaptor.forClass(Map.class);
    verify(outboundRouteInvoker).invoke(eq("demo-submit"), ctxCaptor.capture());
    assertThat(ctxCaptor.getValue()).isEqualTo(enriched);
  }

  @Test
  void wrapsNonMapOutcomeUnderResultKey() {
    when(externalTask.getId()).thenReturn("task-3");
    when(externalTask.getTopicName()).thenReturn("demo-topic");
    when(externalTask.getProcessInstanceId()).thenReturn("proc-3");
    when(externalTask.getActivityId()).thenReturn("activity-3");
    when(externalTask.getAllVariables()).thenReturn(Map.of());
    when(routeProvider.getTaskRoutes()).thenReturn(Map.of("demo-topic", "demo-submit"));
    when(contextEnricher.enrich(eq("demo-topic"), any())).thenAnswer(inv -> inv.getArgument(1));
    when(outboundRouteInvoker.invoke(eq("demo-submit"), any())).thenReturn("plain-string-result");

    dispatcher.execute(externalTask, externalTaskService);

    verify(externalTaskService).complete(
        externalTask, Map.of("result", "plain-string-result"), Map.of());
    verify(varsService).put("proc-3", "activity-3_result", "plain-string-result");
  }

  @Test
  void handlesFailureWhenNoRouteConfiguredForTopic() {
    when(externalTask.getId()).thenReturn("task-2");
    when(externalTask.getTopicName()).thenReturn("unmapped-topic");
    when(externalTask.getProcessInstanceId()).thenReturn("proc-2");
    when(routeProvider.getTaskRoutes()).thenReturn(Map.of());

    dispatcher.execute(externalTask, externalTaskService);

    verify(externalTaskService).handleFailure(
        eq(externalTask), eq("Technical error: IllegalStateException"), anyString(), eq(0), anyLong());
    verifyNoMoreInteractions(outboundRouteInvoker);
  }

  @Test
  void handlesFailureWhenRouteInvocationThrows() {
    when(externalTask.getId()).thenReturn("task-4");
    when(externalTask.getTopicName()).thenReturn("broken-topic");
    when(externalTask.getProcessInstanceId()).thenReturn("proc-4");
    when(externalTask.getAllVariables()).thenReturn(new HashMap<>());
    when(routeProvider.getTaskRoutes()).thenReturn(Map.of("broken-topic", "broken-route"));
    when(contextEnricher.enrich(eq("broken-topic"), any())).thenAnswer(inv -> inv.getArgument(1));
    RuntimeException failure = new IllegalStateException("route blew up");
    when(outboundRouteInvoker.invoke(eq("broken-route"), any())).thenThrow(failure);

    dispatcher.execute(externalTask, externalTaskService);

    verify(externalTaskService).handleFailure(
        eq(externalTask), eq("Technical error: IllegalStateException"),
        eq(failure.getMessage()), eq(0), anyLong());
  }
}
