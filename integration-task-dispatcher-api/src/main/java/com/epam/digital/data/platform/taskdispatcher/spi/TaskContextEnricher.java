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

package com.epam.digital.data.platform.taskdispatcher.spi;

import java.util.Map;

/**
 * The override point for per-request logic that a flat topic -> route-name config entry
 * cannot express -- most concretely, building the {@code Applicant-Context} header value
 * (via {@code ApplicantContextProvider.getApplicantContext()} today) before {@link
 * com.epam.digital.data.platform.gateway.outbound.spi.OutboundRouteInvoker#invoke} is
 * called. Previously this lived in the deployment's own Camel/Groovy route content, which could call
 * any Spring bean by type; removing the Camel engine removes that generic hook, so
 * this interface replaces it with a single, explicit, pluggable bean -- the same shape as
 * {@code integration-outbound-gateway}'s own country-override points
 * ({@code ApplicantClaimsResolver}, {@code AccessTokenRetentionPolicy}), not a per-topic
 * Java class.
 */
public interface TaskContextEnricher {

  /**
   * @param topic the Camunda topic name the current task was fetched for
   * @param ctx   the base ctx this module built from task variables (mutable copy)
   * @return the ctx to pass to {@code OutboundRouteInvoker.invoke(routeName, ctx)} -- may be
   *     the same map, enriched in place, or a different one entirely
   */
  Map<String, Object> enrich(String topic, Map<String, Object> ctx);
}
