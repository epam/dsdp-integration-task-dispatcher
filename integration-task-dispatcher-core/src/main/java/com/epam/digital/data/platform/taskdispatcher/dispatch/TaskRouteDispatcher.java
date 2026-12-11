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

import com.epam.digital.data.platform.gateway.outbound.spi.OutboundRouteInvoker;
import com.epam.digital.data.platform.storage.context.service.ApplicationContextService;
import com.epam.digital.data.platform.taskdispatcher.spi.TaskContextEnricher;
import com.epam.digital.data.platform.taskdispatcher.spi.TaskRouteProvider;
import com.epam.digital.data.platform.taskworker.handler.AbstractExternalTaskHandler;
import io.micrometer.observation.ObservationRegistry;
import java.util.HashMap;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.camunda.bpm.client.task.ExternalTask;
import org.camunda.bpm.client.task.ExternalTaskService;
import org.jspecify.annotations.NonNull;
import org.springframework.stereotype.Component;

/**
 * The direct generic successor to today's {@code AbstractDigitalBridgeWorker}: same base class
 * ({@link AbstractExternalTaskHandler}, giving it the identical fetch/lock -> execute ->
 * complete-or-fail lifecycle, distributed tracing, and standardized BPMN-error/retry handling
 * every other platform worker gets), but {@code executeServiceCall(...)} is replaced by a direct
 * call to {@link OutboundRouteInvoker#invoke} -- no Camel, no route engine, no
 * {@code CamelContext} owned by this module. This mirrors what other
 * workers do today: plain Java, straight to the outbound call, nothing in between. No
 * per-integration Java class is needed -- adding a new Camunda topic is a {@link
 * TaskRouteProvider} config entry (plus a {@code TaskTopicSubscriptions} entry), not a new worker
 * class or route file. {@link TaskContextEnricher} is the one remaining per-country hook for
 * request-time logic a flat config map can't express (e.g. the deployment's {@code Applicant-Context}
 * header, see its own javadoc).
 *
 * <p><b>External application context, preserved too</b>: the deployment's {@code ResponseStorageService}
 * stashes every response into {@link ApplicationContextService}, keyed by activity, so the BPMN
 * process can inspect the full payload without bloating Camunda's own process variables. This
 * class does the same, generically -- the route's raw outcome is stored under
 * {@code {activityId}_result} before being (optionally trimmed down to) the task's completion
 * variables.
 *
 * <p><b>Completion timing</b> {@link
 * OutboundRouteInvoker#invoke} is blocking, and its return value completes the task
 * immediately, in this same handler invocation -- there is no "wait for an async callback"
 * branch. The later asynchronous provider callback is entirely separate
 * (integration-inbound-gateway's own callback route content, delivering a Camunda message
 * correlation) and this class has no role in it.
 */
@Slf4j
@Component
public class TaskRouteDispatcher extends AbstractExternalTaskHandler {

  private static final String RESULT_SUFFIX = "_result";

  private final TaskRouteProvider routeProvider;
  private final TaskContextEnricher contextEnricher;
  private final OutboundRouteInvoker outboundRouteInvoker;

  public TaskRouteDispatcher(
      ApplicationContextService applicationContextService,
      ObservationRegistry observationRegistry,
      TaskRouteProvider routeProvider,
      TaskContextEnricher contextEnricher,
      OutboundRouteInvoker outboundRouteInvoker) {
    super(applicationContextService, observationRegistry);
    this.routeProvider = routeProvider;
    this.contextEnricher = contextEnricher;
    this.outboundRouteInvoker = outboundRouteInvoker;
  }

  @Override
  @SuppressWarnings("unchecked")
  protected Map<String, Object> executeExternalTask(
      @NonNull ExternalTask externalTask,
      @NonNull ExternalTaskService externalTaskService) {
    String topic = externalTask.getTopicName();
    log.info("Dispatching task: id={}, topic={}, processInstanceId={}",
        externalTask.getId(), topic, externalTask.getProcessInstanceId());

    String routeName = routeProvider.getTaskRoutes().get(topic);
    if (routeName == null) {
      throw new IllegalStateException("No outbound route configured for topic: " + topic);
    }

    Map<String, Object> ctx = new HashMap<>(externalTask.getAllVariables());
    ctx.put("applicationId", externalTask.getProcessInstanceId());
    ctx = contextEnricher.enrich(topic, ctx);

    Object outcome = outboundRouteInvoker.invoke(routeName, ctx);

    applicationContextService.vars().put(
        externalTask.getProcessInstanceId(),
        externalTask.getActivityId() + RESULT_SUFFIX,
        outcome);

    Map<String, Object> result =
        outcome instanceof Map ? (Map<String, Object>) outcome : Map.of("result", outcome);
    log.info("Task completed: id={}, topic={}, route={}", externalTask.getId(), topic, routeName);
    return result;
  }
}
