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

package com.epam.digital.data.platform.taskdispatcher.outbound;

import com.epam.digital.data.platform.gateway.outbound.client.IntegrationOutboundGatewayClient;
import com.epam.digital.data.platform.gateway.outbound.spi.OutboundRouteInvoker;
import java.util.Map;
import lombok.RequiredArgsConstructor;

/**
 * OSS default {@link OutboundRouteInvoker}: calls a separately-deployed
 * {@code integration-outbound-gateway} over HTTP via the Feign-backed
 * {@link IntegrationOutboundGatewayClient} (registered by {@link OutboundGatewayClientConfig}).
 * The {@code outbound-gateway.base-url} property now resolves directly on the Feign
 * client's {@code @FeignClient(url = ...)} -- same property name as before, just read by
 * Spring/Feign instead of this bean.
 *
 * <p>This bean lives in {@code integration-task-dispatcher-core} -- NOT in
 * {@code integration-inbound-gateway-core} -- per the module boundary:
 * {@code integration-outbound-gateway} "knows about requests from UI and from dispatcher
 * only"; {@code integration-task-dispatcher} is the dispatcher, so it is the one with a
 * legitimate dependency on outbound-gateway's API/client. {@code
 * integration-inbound-gateway} has none at all.
 *
 * <p>Active in both canonical installations -- the reference implementations do not
 * depend on being co-located either
 * (they're two separate deployables today, exactly as this bean assumes).
 */
@RequiredArgsConstructor
public class RemoteOutboundRouteInvoker implements OutboundRouteInvoker {

  private final IntegrationOutboundGatewayClient client;

  @Override
  public Object invoke(String routeName, Map<String, Object> ctx) {
    return client.invoke(routeName, ctx);
  }
}
