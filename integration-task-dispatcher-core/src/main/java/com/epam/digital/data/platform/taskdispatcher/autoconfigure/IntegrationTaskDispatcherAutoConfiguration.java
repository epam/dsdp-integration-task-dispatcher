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

package com.epam.digital.data.platform.taskdispatcher.autoconfigure;

import com.epam.digital.data.platform.gateway.outbound.client.IntegrationOutboundGatewayClient;
import com.epam.digital.data.platform.gateway.outbound.spi.OutboundRouteInvoker;
import com.epam.digital.data.platform.taskdispatcher.config.ConfiguredTaskRouteProvider;
import com.epam.digital.data.platform.taskdispatcher.config.ConfiguredTaskTopicSubscriptions;
import com.epam.digital.data.platform.taskdispatcher.config.NoopTaskContextEnricher;
import com.epam.digital.data.platform.taskdispatcher.outbound.RemoteOutboundRouteInvoker;
import com.epam.digital.data.platform.taskdispatcher.spi.TaskContextEnricher;
import com.epam.digital.data.platform.taskdispatcher.spi.TaskRouteProvider;
import com.epam.digital.data.platform.taskdispatcher.spi.TaskTopicSubscriptions;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;

/**
 * {@code afterName} (string-based) deliberately, not {@code after = SomeClass.class} --
 * referencing {@code IntegrationOutboundGatewayAutoConfiguration} by class would force a
 * compile dependency on {@code integration-outbound-gateway-core}, which this module must
 * NOT have (see pom.xml). Ensures that IF a future installation co-locates
 * {@code integration-outbound-gateway-core} too, its real in-process {@code
 * OutboundRouteInvokerImpl} bean (unconditional) wins over this module's own {@code
 * @ConditionalOnMissingBean} HTTP default ({@code RemoteOutboundRouteInvoker})
 * deterministically. Neither of the two canonical installations actually does this today
 * (outbound-gateway is always a separate deployable), so this ordering is currently a
 * no-op in practice.
 *
 * <p>No relationship to {@code integration-inbound-gateway}'s own autoconfiguration at
 * all -- this module no longer calls into inbound-gateway for anything. It owns no Camel
 * engine either; {@code TaskRouteDispatcher} resolves a topic to a route name via {@code
 * config/ConfiguredTaskRouteProvider} and calls {@code OutboundRouteInvoker} directly.
 */
@AutoConfiguration(
    afterName = "com.epam.digital.data.platform.gateway.outbound.autoconfigure.IntegrationOutboundGatewayAutoConfiguration")
@ComponentScan(basePackages = "com.epam.digital.data.platform.taskdispatcher")
public class IntegrationTaskDispatcherAutoConfiguration {

  // @ConditionalOnMissingBean has to sit on these @Bean methods: on a scanned @Component it
  // matches the class's own bean definition and the default would never be created.

  @Bean
  @ConditionalOnMissingBean(TaskRouteProvider.class)
  public ConfiguredTaskRouteProvider configuredTaskRouteProvider() {
    return new ConfiguredTaskRouteProvider();
  }

  @Bean
  @ConditionalOnMissingBean(TaskTopicSubscriptions.class)
  public ConfiguredTaskTopicSubscriptions configuredTaskTopicSubscriptions() {
    return new ConfiguredTaskTopicSubscriptions();
  }

  @Bean
  @ConditionalOnMissingBean(TaskContextEnricher.class)
  public NoopTaskContextEnricher noopTaskContextEnricher() {
    return new NoopTaskContextEnricher();
  }

  @Bean
  @ConditionalOnMissingBean(OutboundRouteInvoker.class)
  public RemoteOutboundRouteInvoker remoteOutboundRouteInvoker(
      IntegrationOutboundGatewayClient client) {
    return new RemoteOutboundRouteInvoker(client);
  }
}
