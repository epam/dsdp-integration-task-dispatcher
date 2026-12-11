# AGENTS.md

Guidance for agentic coding tools working in `integration-task-dispatcher`.

## Status

This proof of concept uses one handler (TaskRouteDispatcher) for all configured Camunda topics.
The handler maps each topic to an outbound route and invokes it over HTTP. Keep the route
mapping in configuration so that adding a topic does not require a new worker class.

---

## Build & Test Commands

```shell
# Full build: compile + unit tests + JaCoCo coverage check (>=80% line, whole reactor bundle)
mvn clean package

# Build using the Nexus artifact repository (required for platform artifacts: ddm-starter-*,
# camunda-external-task-worker-starter, integration-outbound-gateway-*)
mvn clean package -P nexus

# Build without tests
mvn clean package -DskipTests

# Unit tests only (integration-task-dispatcher-core is the only module with tests today)
mvn test -pl integration-task-dispatcher-core

# Run a single test class
mvn test -pl integration-task-dispatcher-core -Dtest=TaskRouteDispatcherTest

# Run a single test method
mvn test -pl integration-task-dispatcher-core -Dtest=TaskRouteDispatcherTest#shouldDispatchAndStoreResult

# Run the app locally against a local Camunda, outbound gateway, and
# application-external-context-service
mvn spring-boot:run -pl integration-task-dispatcher-app
```

There is no `src/it` module and no failsafe plugin anywhere in the reactor — everything under
`src/test/java` runs via Surefire. JaCoCo enforces an 80% line-coverage minimum over the whole
reactor `BUNDLE` (not per-module/per-package); `*Application.class` is excluded.

---

## Architecture

Three-module Maven reactor (Spring Boot 4.1.x, Spring Cloud 2025.1.x, Java 21):

| Module | Role |
|---|---|
| `integration-task-dispatcher-api` | SPI only: `TaskRouteProvider`, `TaskTopicSubscriptions`, `TaskContextEnricher`. No implementations, no Spring. |
| `integration-task-dispatcher-core` | OSS default implementations, autoconfiguration, and the dispatcher itself. |
| `integration-task-dispatcher-app` | Runnable Spring Boot app; depends only on `-core` (no relationship to `integration-inbound-gateway` at all). |

### Dispatch flow

`TaskRouteDispatcherRunner` (an `ApplicationReadyEvent` listener) subscribes one handler to an
arbitrary, **runtime-determined** list of topics via the raw `camunda-external-task-client`
(`ExternalTaskClient.subscribe(topic).handler(dispatcher).open()` in a loop) — this bypasses
`@ExternalTaskSubscription`'s one-topic-per-class, compile-time binding, which can't express a
config-driven topic list.

For each fetched task, `TaskRouteDispatcher` (extends `AbstractExternalTaskHandler`, the same
base class `AbstractDigitalBridgeWorker` extends — identical fetch/lock → execute →
complete-or-fail lifecycle, tracing, and BPMN-error/retry handling):

1. Looks up `routeProvider.getTaskRoutes().get(topic)` to get the outbound route name; throws
   `IllegalStateException` if the topic has no configured route.
2. Builds a `ctx` map from the task's process variables, adds `applicationId`, then passes it
   through `TaskContextEnricher.enrich(topic, ctx)` — the one remaining per-country hook for
   request-time logic a flat config map can't express (the deployment's `Applicant-Context` header is the
   motivating example).
3. Calls `OutboundRouteInvoker.invoke(routeName, ctx)` directly — **no Camel, no route engine**
   owned by this module, mirroring the reference implementation's real workers (plain Java straight
   to the outbound call).
4. Stores the outcome into `ApplicationContextService` under `{activityId}_result` (the same
   "external application context" the deployment's `ResponseStorageService` writes HTTP response
   bodies/headers into), then returns it as the task's completion variables.

`invoke` is **blocking** and its return value completes the task in the same handler invocation —
there is no async-callback branch here. The later asynchronous provider callback is entirely
separate (`integration-inbound-gateway`'s own callback route), and this module has no role in it.

### SPI / override points (all `@ConditionalOnMissingBean`, OSS defaults in `-core/config`)

| SPI | OSS default | Reads |
|---|---|---|
| `TaskRouteProvider` | `ConfiguredTaskRouteProvider` | `integration-task-dispatcher.task-routes` map |
| `TaskTopicSubscriptions` | `ConfiguredTaskTopicSubscriptions` | `integration-task-dispatcher.topics` comma-list |
| `TaskContextEnricher` | `NoopTaskContextEnricher` | pass-through |

A country overrides any of these with its own bean instead of adding Java classes per
topic. Adding a topic to the OSS default is a `values.yaml`/config change only.

### Outbound call

`RemoteOutboundRouteInvoker` (the OSS default `OutboundRouteInvoker`) calls a separately-deployed
`integration-outbound-gateway` over HTTP via a Feign client
(`OutboundGatewayClientConfig` / `IntegrationOutboundGatewayClient`, `outbound-gateway.base-url`).
This module is the **only** one with a legitimate dependency on `integration-outbound-gateway`'s
API/client — the gateway "knows about requests from UI and from dispatcher only", and this module
is the dispatcher. There is deliberately **no** dependency on `integration-inbound-gateway-api`
anywhere in this reactor.

`IntegrationTaskDispatcherAutoConfiguration` uses `afterName` (string-based), not `after =
X.class`, specifically to avoid forcing a compile dependency on
`integration-outbound-gateway-core`.

---

## Code Style

### General
- Java 21, 2-space indentation, no wildcard imports, no fully-qualified class names in code.
- Prefer constructor injection; never `@Autowired` field injection.
- Use `@NonNull`/`@Nullable` (here: `org.jspecify.annotations`, matching the
  `camunda-external-task-worker-starter` handler base class signatures) on parameters that
  override `AbstractExternalTaskHandler` methods.

### Lombok
- Components with no superclass constructor to call: `@Component` + `@RequiredArgsConstructor`
  (e.g. `TaskRouteDispatcherRunner`, `RemoteOutboundRouteInvoker`).
- `TaskRouteDispatcher` has an **explicit constructor** (no `@RequiredArgsConstructor`) because it
  must call `super(applicationContextService, observationRegistry)` — same pattern
  the reference implementation's workers use for the same reason.
- `@Slf4j` on every class that logs.
- Config-properties beans: `@Getter` + `@Setter` + `@ConfigurationProperties(prefix = "...")`.

### Naming
- Classes: `PascalCase`. Methods/variables: `camelCase`. Constants: `UPPER_SNAKE_CASE`.
- SPI interfaces live under `spi/`; OSS default implementations live under `config/`; the
  dispatcher and its runner live under `dispatch/`; outbound-call wiring lives under `outbound/`.
- Config keys use kebab-case (`integration-task-dispatcher.task-routes`,
  `outbound-gateway.base-url`); Camunda topic names and route names are kebab-case strings.

### Javadoc
- Class-level Javadoc is mandatory on every non-trivial class and must state *why*, not just
  *what* — this reactor's Javadoc routinely cites the private SAD sections a design choice
  resolves (see `TaskRouteDispatcher`, `RemoteOutboundRouteInvoker`,
  `IntegrationTaskDispatcherAutoConfiguration`). Keep that citation style when adding new classes
  tied to a specific SAD decision.
- `{@link}`/`{@code}` for cross-references; `<p>` paragraphs for multi-point explanations.

### Error Handling
- Throw `IllegalStateException` for "impossible by config contract" states (e.g. a subscribed
  topic with no configured route in `TaskRouteDispatcher`) — do not add a custom exception type
  for that case; `AbstractExternalTaskHandler` already standardizes BPMN-error/retry handling for
  unchecked exceptions thrown from `executeExternalTask`.

### Imports
- Static imports for well-known constants/methods only.
- `org.jspecify.annotations.NonNull`, not `org.springframework.lang.NonNull`, for parameters that
  override a `camunda-external-task-worker-starter` base-class method signature — match whatever
  the superclass/interface you're overriding actually declares.

---

## Testing Conventions

### Setup
- Pure-Mockito: `@ExtendWith(MockitoExtension.class)`, `@Mock`, `@Captor`.
- `TaskRouteDispatcherTest` uses `@MockitoSettings(strictness = Strictness.LENIENT)` because not
  every mocked collaborator is stubbed in every test — keep that annotation when a test class
  mocks multiple SPI beans but only exercises a subset per test.
- No `@InjectMocks` on `TaskRouteDispatcher` — it has an explicit (non-Lombok) constructor, so
  tests construct it directly with mocks.

### Naming & Structure
- Test method names: `shouldDoXxxWhenYyy()` style, camelCase, no underscores.
- Assertions: AssertJ `assertThat(...)`, not raw JUnit asserts.
- Verify mock interactions with `verify(mock).method(...)` /
  `verify(mock, never()).method(...)`; use `verifyNoMoreInteractions(...)` where the test is
  specifically about not touching a collaborator.
- Use `ArgumentCaptor` to assert on values passed into `ApplicationContextService.vars().put(...)`
  rather than loosely matching with `any()`.

### Coverage
JaCoCo enforces 80% line coverage over the reactor `BUNDLE`, checked at `mvn package`/`mvn
verify` time (root `pom.xml`). `*Application.class` is excluded. Don't add tests just to pad
coverage on classes that are pure wiring (e.g. `IntegrationTaskDispatcherApplication`).

---

## Deployment Templates

`deploy-templates/values.yaml` under `config.*` and `deploy-templates/README.md`'s value table
must stay mirrored with `integration-task-dispatcher-app/src/main/resources/application.yaml`:

- `config.camundaRestUrl` ↔ `camunda.bpm.client.base-url`
- `config.outboundGatewayBaseUrl` ↔ `outbound-gateway.base-url`
- `config.applicationExternalContextServiceBaseUrl` ↔ `storage.externalContext.service.base-url`
- `config.topics` ↔ `integration-task-dispatcher.topics`

Any new or renamed `application.yaml` key needs a matching `values.yaml` entry and a new
alphabetically-ordered row in `deploy-templates/README.md`'s value table (no description column
content, matching the existing rows).

## Docker

The image is built from `integration-task-dispatcher-app/target/*.jar` (the reactor's only
runnable module) — always build with `mvn clean package` (full reactor) before `docker build`,
not `mvn package -pl integration-task-dispatcher-app` alone, since `-app` depends on `-core`
having already been installed/reactor-built. The base image, `dnf --releasever` pinning, and
non-root user setup in `Dockerfile` must stay in lockstep with the other platform services'
Dockerfiles (e.g. the reference implementation) — bump `AL2023_RELEASE` and the base-image digest
together across all of them, not just this one.
