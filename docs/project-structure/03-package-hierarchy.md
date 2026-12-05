# Phase 2 — 03 Package Hierarchy

Root package: **`com.vertex.terminal`** (equal to the application ID, ADR-005). Each module's Android `namespace` equals its root package, so generated `R` and `BuildConfig` classes never collide.

## 1. Module → root package

| Module | Root package (= namespace) |
|--------|----------------------------|
| `:app` | `com.vertex.terminal` |
| `:core` | `com.vertex.terminal.core` |
| `:engine:terminal` | `com.vertex.terminal.engine.emulator` |
| `:engine:terminal-view` | `com.vertex.terminal.engine.view` |
| `:engine:pty` | `com.vertex.terminal.engine.pty` |
| `:engine:shell` | `com.vertex.terminal.engine.shell` |
| `:data:database` | `com.vertex.terminal.data.database` |
| `:data:storage` | `com.vertex.terminal.data.storage` |
| `:data:settings` | `com.vertex.terminal.data.settings` |
| `:data:logs` | `com.vertex.terminal.data.logs` |
| `:platform:security` | `com.vertex.terminal.platform.security` |
| `:platform:services` | `com.vertex.terminal.platform.services` |
| `:platform:notifications` | `com.vertex.terminal.platform.notifications` |
| `:platform:android-integration` | `com.vertex.terminal.platform.integration` |
| `:feature:file-manager` | `com.vertex.terminal.feature.files` |
| `:feature:package-manager` | `com.vertex.terminal.feature.packages` |
| `:feature:plugin-system` | `com.vertex.terminal.feature.plugins` |
| `:feature:backup` | `com.vertex.terminal.feature.backup` |
| `:feature:updater` | `com.vertex.terminal.feature.updater` |
| `:feature:analytics` | `com.vertex.terminal.feature.analytics` |
| `:ui:theme` | `com.vertex.terminal.ui.theme` |
| `:ui:app-shell` | `com.vertex.terminal.ui.shell` |
| `:sdk:plugin-api` | `com.vertex.terminal.plugin.api` (public, stable, versioned separately) |
| `:testing` | `com.vertex.terminal.testing` |
| `:benchmark` | `com.vertex.terminal.benchmark` |

`:engine:terminal` uses `…engine.emulator` rather than `…engine.terminal` to avoid the confusing `com.vertex.terminal.engine.terminal`.

## 2. Sub-package convention

Every module root contains only these sub-packages (architecture 02 §2):

| Sub-package | Visibility | Contents |
|-------------|-----------|----------|
| `api` | `public` | Interfaces, immutable models, sealed result/error types, events. The only package other modules may import |
| `internal` | Kotlin `internal` | Implementations; may have further sub-packages by concern |
| `di` | `public` (Hilt needs it) | Hilt `@Module`s binding `api` interfaces to `internal` implementations |
| `ui` | `public` composables, `internal` ViewModels' helpers | Feature and UI modules only: one sub-package per screen |

Explicit API mode makes forgetting a visibility modifier a compile error.

## 3. Package trees per module

Below, each line is a package; the text after it is what lives there. Type names are the planned public types where they matter for boundaries.

### `:core` — `com.vertex.terminal.core`
```
api.result        Outcome<T, E>, VertexError hierarchy
api.dispatch      dispatcher qualifiers (Io, Emulator, Default), DispatcherProvider
api.time          Clock abstraction
api.id            typed IDs (SessionId, ProfileId, PluginId)
api.bytes         ByteRing, UTF-8 helpers shared by emulator and PTY
```

### `:engine:terminal` — `com.vertex.terminal.engine.emulator`
```
api               TerminalEmulator, TerminalSnapshot, RowSnapshot, CursorState,
                  TerminalEvent (title, bell, cwd, clipboard request, hyperlink), TerminalModes
api.input         KeyEncoder, MouseEncoder, KeyboardProtocol (legacy, kitty)
internal.parser   VtStateMachine, transition tables, Utf8StreamDecoder
internal.dispatch CsiHandler, OscHandler, DcsHandler, EscHandler, SgrParser
internal.screen   ScreenBuffer, Cell packing, StyleTable, GraphemeTable, TabStops, ScrollRegion
internal.scroll   ScrollbackRing (off-heap), LineCodec, Reflow
internal.search   ScrollbackSearch
internal.unicode  generated width and grapheme-break tables
internal.publish  SnapshotPublisher (dirty rows, atomic swap, sync-output gate)
```

### `:engine:terminal-view` — `com.vertex.terminal.engine.view`
```
api               TerminalView (Android View), TerminalViewHost (Compose wrapper), TerminalColors, TerminalFont
internal.render   RowRenderer (RenderNode per row), RunBuilder, BoxDrawing, CursorOverlay, FrameRateVoter
internal.input    VertexInputConnection, HardwareKeyMapper, MouseMapper, GestureHandler
internal.select   SelectionModel, WordBoundaries, HyperlinkHitTest
internal.a11y     RowAccessibilityProvider
```

### `:engine:pty` — `com.vertex.terminal.engine.pty`
```
api               PtySpawner, PtyProcess, LaunchSpec, WindowSize, ExitStatus, SpawnError
internal          NativePty (JNI), PtySpawnerImpl, ProcessReaper, PtyStreams
di
```

### `:engine:shell` — `com.vertex.terminal.engine.shell`
```
api               ShellLauncher, ShellProfile, LaunchRequest
internal.env      EnvironmentBuilder (allowlist, TERMUX_* compatibility, PS1 default)
internal.resolve  LoginShellResolver, ShebangPolicy
di
```

### `:data:database` — `com.vertex.terminal.data.database`
```
api               VertexDatabaseAccess, VertexDatabaseFactory
api.model         immutable records and drafts (ProfileRecord, SessionRecord, RepositoryRecord, …)
api.store         store interfaces: ProfileStore, SessionStore, RepositoryStore, PackageIndexStore,
                  PackageTransactionStore, PluginStore, AuditLogStore, with typed errors
internal          VertexDatabase (Room), VertexMigrations, entity↔record mappers
internal.entity   one entity per table
internal.dao      Room DAOs (internal)
internal.store    Room-backed store implementations
di                DatabaseModule (provides the access object and each store)
```

### `:data:storage` — `com.vertex.terminal.data.storage`
```
api               VertexPaths (prefix, home, staging, tmp, run), FileSystemGateway, SafBridge, PathPolicy
internal
di
```

### `:data:settings` — `com.vertex.terminal.data.settings`
```
api               SettingsRepository (StateFlow of VertexSettings), setting groups: Appearance, Terminal,
                  Keyboard, Security, Packages, Privacy
internal          proto serializer, migrations
di
```

### `:data:logs` — `com.vertex.terminal.data.logs`
```
api               VertexLog, LogEntry, LogExporter
internal          RingBufferSink, Redactor
di
```

### `:platform:security` — `com.vertex.terminal.platform.security`
```
api.crypto        KeyManager, Aead wrapper, PassphraseKdf
api.verify        SignatureVerifier, CertificatePinStore
api.audit         AuditLog, AuditEvent types
api.policy        PolicyEngine, TerminalOutputPolicy (OSC 52 etc.), SecureModeController
internal          Keystore/StrongBox, Tink, Argon2id implementations
di
```

### `:platform:services` — `com.vertex.terminal.platform.services`
```
api               SessionManager, Session, SessionState, SessionDescriptor
internal.session  SessionServiceImpl (foreground), SessionReader, SessionWriter, ChildProcessMonitor
internal.bridge   CliBridgeServer (Unix socket, SO_PEERCRED), command router
internal.exit     ExitInfoReporter (ApplicationExitInfo)
di
```

### `:platform:notifications` — `com.vertex.terminal.platform.notifications`
```
api               VertexNotifications, channels
internal
di
```

### `:platform:android-integration` — `com.vertex.terminal.platform.integration`
```
api               WindowEnvironment (DeX, multi-window, density), ClipboardGateway, ShareHandler,
                  ExternalKeyboardMonitor, MetaKeyCapture
internal.dex      Samsung DeX detection and meta-key capture
internal.intent   open-with / share receivers, RunCommandService (permission-gated)
internal.documents HomeDocumentsProvider
di
```

### Feature modules — `com.vertex.terminal.feature.<name>`
Same shape for each:
```
api               the feature's entry points other modules may call (e.g. PackageOperations)
                  and its navigation route
internal          domain logic and repositories
di
ui.<screen>       one package per screen: <Screen>Screen.kt, <Screen>ViewModel.kt, <Screen>UiState.kt
```
Screens planned: files (`browser`, `preview`), packages (`catalog`, `details`, `operations`, `repositories`, `repair`), plugins (`list`, `approval`, `permissions`), backup (`create`, `restore`), updater (`status`), analytics (`diagnostics`).

### `:ui:theme` — `com.vertex.terminal.ui.theme`
```
color             AMOLED true-black scheme, dynamic colour option, terminal palettes
type              typography, terminal font families
shape, spacing
component         shared Vertex components (top bars, list items, extra-keys key)
```

### `:ui:app-shell` — `com.vertex.terminal.ui.shell`
```
navigation        VertexNavHost, routes from each feature's api
terminal          TerminalScreen, session tabs, extra-keys row, split panes (DeX)
sessions          session drawer/list
settings          settings screens (groups mirror :data:settings)
adaptive          phone / landscape / DeX layouts (window size classes)
```

## 4. Naming rules

* Interfaces get the plain name (`SessionManager`); implementations add `Impl` only when there is exactly one (`SessionManagerImpl`), otherwise a descriptive prefix.
* `UiState` classes are immutable `data class`es; one per screen.
* No `Utils`/`Helper`/`Manager`-of-everything classes; each type has one responsibility (SOLID, DEVELOPMENT_RULES.md).
* Test classes mirror the package of the class under test, suffix `Test` (JVM) or `InstrumentedTest` (device).
