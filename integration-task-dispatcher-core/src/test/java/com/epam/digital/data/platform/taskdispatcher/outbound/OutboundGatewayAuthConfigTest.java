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
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.epam.digital.data.platform.gateway.outbound.client.IntegrationOutboundGatewayClient;
import com.epam.digital.data.platform.integration.idm.service.IdmService;
import feign.RequestTemplate;
import feign.Target;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;

class OutboundGatewayAuthConfigTest {

  @Test
  void shouldAddSystemUserTokenToOutboundGatewayRequests() {
    var idmService = mock(IdmService.class);
    when(idmService.getClientAccessToken()).thenReturn("system-token");
    var template = templateFor(IntegrationOutboundGatewayClient.class);

    interceptorWith(idmService).apply(template);

    assertThat(template.headers().get("X-Access-Token")).containsExactly("system-token");
  }

  @Test
  void shouldNotTouchRequestsOfOtherFeignClients() {
    var idmService = mock(IdmService.class);
    var template = templateFor(Runnable.class);

    interceptorWith(idmService).apply(template);

    assertThat(template.headers()).doesNotContainKey("X-Access-Token");
  }

  @Test
  void shouldLeaveRequestsUnchangedWithoutSystemUserAuth() {
    var template = templateFor(IntegrationOutboundGatewayClient.class);

    interceptorWith(null).apply(template);

    assertThat(template.headers()).doesNotContainKey("X-Access-Token");
  }

  private static feign.RequestInterceptor interceptorWith(IdmService idmService) {
    @SuppressWarnings("unchecked")
    ObjectProvider<IdmService> provider = mock(ObjectProvider.class);
    org.mockito.Mockito.doAnswer(invocation -> {
      if (idmService != null) {
        invocation.<java.util.function.Consumer<IdmService>>getArgument(0).accept(idmService);
      }
      return null;
    }).when(provider).ifAvailable(org.mockito.ArgumentMatchers.any());
    return new OutboundGatewayAuthConfig().outboundGatewayAccessTokenInterceptor(provider);
  }

  private static RequestTemplate templateFor(Class<?> clientType) {
    var template = new RequestTemplate();
    template.feignTarget(new Target.HardCodedTarget<>(clientType, "http://outbound"));
    return template;
  }
}
