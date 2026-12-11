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

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.epam.digital.data.platform.gateway.outbound.client.IntegrationOutboundGatewayClient;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class RemoteOutboundRouteInvokerTest {

  @Mock
  private IntegrationOutboundGatewayClient client;

  @Test
  void delegatesToTheInjectedFeignClient() {
    RemoteOutboundRouteInvoker invoker = new RemoteOutboundRouteInvoker(client);
    when(client.invoke("registry-route", Map.of("voen", "123"))).thenReturn("delegated-result");

    Object result = invoker.invoke("registry-route", Map.of("voen", "123"));

    assertThat(result).isEqualTo("delegated-result");
    verify(client).invoke("registry-route", Map.of("voen", "123"));
  }

  @Test
  void delegatesEachCallWithoutCachingAResult() {
    RemoteOutboundRouteInvoker invoker = new RemoteOutboundRouteInvoker(client);
    when(client.invoke("route-1", Map.of())).thenReturn("first");
    when(client.invoke("route-2", Map.of())).thenReturn("second");

    assertThat(invoker.invoke("route-1", Map.of())).isEqualTo("first");
    assertThat(invoker.invoke("route-2", Map.of())).isEqualTo("second");
  }
}
