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

package com.epam.digital.data.platform.taskdispatcher.config;

import com.epam.digital.data.platform.taskdispatcher.spi.TaskContextEnricher;
import java.util.Map;

/**
 * OSS default {@link TaskContextEnricher}: no deployment-specific identity/claims lookup exists in this
 * generic module, so the ctx is passed through unchanged. A country with an
 * {@code ApplicantContextProvider}-equivalent overrides this bean.
 */
public class NoopTaskContextEnricher implements TaskContextEnricher {

  @Override
  public Map<String, Object> enrich(String topic, Map<String, Object> ctx) {
    return ctx;
  }
}
