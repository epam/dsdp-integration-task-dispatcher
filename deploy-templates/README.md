# integration-task-dispatcher

![Version: 0.1.0](https://img.shields.io/badge/Version-0.1.0-informational?style=flat-square) ![Type: application](https://img.shields.io/badge/Type-application-informational?style=flat-square) ![AppVersion: 0.1.0](https://img.shields.io/badge/AppVersion-0.1.0-informational?style=flat-square)

Dispatches Camunda external tasks to configured outbound routes and stores response data through the application context service.

**Homepage:** <https://github.com/epam/dsdp-integration-task-dispatcher>

## Maintainers

| Name | Email | Url |
| ---- | ------ | --- |
| DEV Team |  |  |

## Source Code

* <https://github.com/epam/dsdp-integration-task-dispatcher>

## Values

| Key | Type | Default | Description |
|-----|------|---------|-------------|
| autoscaling.enabled | bool | `false` |  |
| clusterName | string | `""` |  |
| config.applicationExternalContextServiceBaseUrl | string | `"http://application-external-context:8080/v1alpha/applications"` |  |
| config.audit.kafka.schemaRegistryUrl | string | `""` |  |
| config.camunda.dateFormat | string | `""` |  |
| config.camunda.lockDuration | int | `30000` |  |
| config.camundaRestUrl | string | `"http://bpms:8080/api"` |  |
| config.outboundGatewayBaseUrl | string | `"http://integration-outbound-gateway:8080"` |  |
| config.rabbitmq.concurrentConsumers | int | `1` |  |
| config.rabbitmq.consecutiveActiveTrigger | int | `10` |  |
| config.rabbitmq.consecutiveIdleTrigger | int | `10` |  |
| config.rabbitmq.enabled | bool | `false` |  |
| config.rabbitmq.exchangeName | string | `""` |  |
| config.rabbitmq.maxConcurrentConsumers | int | `5` |  |
| config.rabbitmq.prefetchCount | int | `1` |  |
| config.rabbitmq.retryInitialIntervalMs | int | `1000` |  |
| config.rabbitmq.retryMaxAttempts | int | `3` |  |
| config.rabbitmq.retryMaxIntervalMs | int | `30000` |  |
| config.rabbitmq.retryMultiplier | float | `2` |  |
| config.rabbitmq.secretName | string | `"rabbitmq-credentials"` |  |
| config.rabbitmq.ssl.enabled | bool | `true` |  |
| config.rabbitmq.startConsumerMinIntervalMs | int | `10000` |  |
| config.rabbitmq.stopConsumerMinIntervalMs | int | `60000` |  |
| config.rabbitmq.virtualHost | string | `"/"` |  |
| config.server.port | int | `8082` |  |
| config.taskRoutes | object | `{}` |  |
| config.topics | string | `"demo-task-topic"` |  |
| image.pullSecrets | list | `[]` |  |
| image.repository | string | `"integration-task-dispatcher"` |  |
| image.tag | string | `"0.1.0"` |  |
| kafka.bootstrapServers | string | `""` |  |
| kafka.schemaRegistrySecretName | string | `"kafka-schema-registry-tls"` |  |
| kafka.secretName | string | `"kafka-tls-pem"` |  |
| kafka.ssl.enabled | bool | `true` |  |
| keycloak.systemUser.clientId | string | `""` |  |
| keycloak.systemUser.realm | string | `""` |  |
| keycloak.systemUser.secretKey | string | `"clientSecret"` |  |
| keycloak.systemUser.secretName | string | `""` |  |
| keycloak.url | string | `""` |  |
| replicaCount | int | `1` |  |
| resources.limits.memory | string | `"512Mi"` |  |
| resources.requests.cpu | string | `"100m"` |  |
| resources.requests.memory | string | `"256Mi"` |  |
| service.port | int | `8082` |  |
| service.type | string | `"ClusterIP"` |  |
| serviceAccount.annotations | object | `{}` |  |
| serviceAccount.automount | bool | `true` |  |
| serviceAccount.create | bool | `false` |  |
| serviceAccount.name | string | `""` |  |
