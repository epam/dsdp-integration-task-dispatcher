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

package com.epam.digital.data.platform.taskdispatcher.app;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;

/**
 * Has no dependency on integration-inbound-gateway at all, and owns no Camel engine of its
 * own. Resolves each Camunda topic to an outbound route name via config ({@code
 * integration-task-dispatcher.task-routes}) and reaches integration-outbound-gateway over
 * HTTP via {@code RemoteOutboundRouteInvoker}.
 */
@SpringBootApplication
@EnableCaching
public class IntegrationTaskDispatcherApplication {

  public static void main(String[] args) {
    SpringApplication.run(IntegrationTaskDispatcherApplication.class, args);
  }
}
