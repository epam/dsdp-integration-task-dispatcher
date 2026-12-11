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
 * Supplies the topic -> outbound-route-name mapping: keyed by Camunda topic name, valued by
 * the {@code integration-outbound-gateway} route name that topic should invoke via {@code
 * OutboundRouteInvoker.invoke(routeName, ctx)}. No route *content* lives here -- this module
 * does not run a Camel engine of its own; the mapping is plain config, mirroring how the
 * reference implementation's real worker classes call out directly with no in-process
 * route engine either. This is the only module
 * with a legitimate reason to depend on {@code integration-outbound-gateway} (it is the one
 * that actually calls {@code OutboundRouteInvoker}).
 */
public interface TaskRouteProvider {

  Map<String, String> getTaskRoutes();
}
