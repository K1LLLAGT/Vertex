# Phase 2 — 04 Module Boundaries and Dependency Relationships

## 1. Final dependency graph

This is the graph Phase 3 will build, after Phase 2's two corrections to the architecture graph: `:ui:theme` is a foundation module, and `:ui:app-shell` depends on the features whose screens it places.

```mermaid
flowchart TB
  app[":app"]
  shell[":ui:app-shell"]
  subgraph F["feature (no edges between these)"]
    fm[file-manager]
    pm[package-manager]
    ps[plugin-system]
    bk[backup]
    up[updater]
    an[analytics]
  end
  subgraph P["platform"]
    svc[services]
    integ[android-integration]
    sec[security]
    notif[notifications]
  end
  subgraph E["engine"]
    tv[terminal-view]
    term[terminal]
    pty[pty]
    sh[shell]
  end
  subgraph D["data"]
    db[database]
    st[storage]
    set[settings]
    logs[logs]
  end
  subgraph FD["foundation"]
    core[":core"]
    theme[":ui:theme"]
    sdk[":sdk:plugin-api"]
  end

  app --> shell & F & svc & integ & sec & db
  shell --> F & tv & svc & integ & set & theme
  fm --> st & sec
  pm --> st & db & sec & svc
  ps --> sdk & db & sec
  bk --> st & db & set & sec
  up --> set & sec
  an --> set & logs
  F --> theme
  svc --> term & pty & sh & db & set & notif
  integ --> st & set
  sec --> db & logs
  tv --> term & theme
  sh --> pty & st & set
  term --> core
  pty --> core
  D --> core
```

## 2. What crosses each boundary

| Boundary | Allowed to cross | Never crosses |
|----------|------------------|---------------|
| UI ↔ ViewModel | Immutable `UiState` (StateFlow), one-shot events (SharedFlow), user intents as function calls | Repositories, DAOs, Android `Context` in state |
| Feature ↔ platform/data | `api` interfaces and models; `Outcome` results | Room entities, `internal` types, Android framework objects except `Uri` |
| Emulator ↔ renderer | `TerminalSnapshot` (immutable, shared clean rows), `TerminalEvent` flow, input bytes | The live screen buffer; any lock |
| Kotlin ↔ native (`:engine:pty`) | Primitive arrays, strings, file descriptors wrapped as `ParcelFileDescriptor` | Kotlin objects, callbacks from native threads into the JVM |
| App ↔ shell processes | PTY bytes; CLI bridge requests over the Unix socket | Binder, shared memory |
| App ↔ plugins | AIDL from `:sdk:plugin-api` only, capability-checked | Any Vertex class; any code loading |
| Room ↔ rest | Store interfaces in `:data:database` `api` returning immutable records | Entities and DAOs (both `internal`) |

## 3. Who owns which Android components

| Component | Declared in manifest of | Exported |
|-----------|------------------------|----------|
| `MainActivity` | `:app` | Yes (launcher) |
| `SessionService` (foreground) | `:platform:services` | No |
| `PackageService` | `:feature:package-manager` | No |
| `PluginHostService` | `:feature:plugin-system` | Yes, permission-gated (architecture 07 §5) |
| `RunCommandService` | `:platform:android-integration` | Yes, dangerous permission + off by default (07 §7) |
| `HomeDocumentsProvider` | `:platform:android-integration` | Yes (system picker only) |
| Share / open-with activities | `:platform:android-integration` | Yes |
| WorkManager workers (update check) | `:feature:package-manager`, `:feature:updater` | No |

Manifests merge into `:app`; each component lives with the module that implements it, so removing a module removes its components.

## 4. Hilt graph boundaries

* `SingletonComponent`: repositories, `SessionManager`, `KeyManager`, database, settings, loggers.
* `ServiceComponent`: per-service collaborators in `:platform:services`.
* `ViewModelComponent`: use cases consumed by a single ViewModel.
* Every module binds only its own `api` interfaces. Cross-feature wiring (for example backup reading the package list through a `:data:database` interface) is bound in `:app`'s `di` package, which is the only place that sees all features.

## 5. Testing boundaries (feeds Phase 13)

| Module kind | JVM tests | Device tests |
|-------------|-----------|--------------|
| `:core`, `:engine:terminal` | Full (parser conformance vectors, screen model, scrollback, reflow) | — |
| `:engine:pty`, `:engine:shell` | Environment building, launch specs | Real PTY spawning on the S24 Ultra |
| `:data:*` | Repository logic on in-memory/real temp stores | Room migrations (`MigrationTestHelper`), DataStore |
| `:platform:*` | Policy engine, audit rules | Keystore, services, socket peer checks |
| `:feature:*` | ViewModels with real repositories on temp stores (no mocks, DEVELOPMENT_RULES.md) | Compose UI tests per screen |
| `:benchmark` | — | Macrobenchmark: startup, keystroke latency, scroll jank, 4K DeX redraw |

## 6. Change rules

* Adding a module requires a row in architecture 02, a layer in 02 §7 of this set, and an entry in `settings.gradle.kts`; the layer check refuses unknown path prefixes.
* Changing anything in `:sdk:plugin-api` `api` requires a plugin API version bump.
* Room schema changes require a committed schema JSON and a migration test.
