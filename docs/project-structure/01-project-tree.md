# Phase 2 — 01 Project Tree

Status: **Draft for approval** (2026-12-05). This describes the Android Studio project that Phase 3 onward will fill in. It contains no implementation code; file names listed under a module are the files that module's phase will create.

Repository: https://github.com/K1LLLAGT/Vertex (canonical source of truth). Application ID `com.vertex.terminal`, MIT licence.

## 1. Repository root

```
Vertex/
├── .github/
│   └── workflows/                    CI pipelines (Phase 14)
├── .editorconfig                     Kotlin style (ktlint rules) for every module
├── .gitignore                        existing; adds local.properties, *.hprof, .kotlin/
├── LICENSE                           MIT (ADR-011)
├── README.md                         existing; updated with tagline, build steps (Phase 12)
├── DECISIONS.md                      existing decision log; points to docs/architecture/08
├── MASTER_PROMPT.md … MODULES.md     existing planning documents, unchanged
├── SystemProfile/                    existing device dumps
├── docs/
│   ├── architecture/                 Phase 1 documents (approved)
│   └── project-structure/            Phase 2 documents (this set)
│
├── settings.gradle.kts               module list, plugin and dependency repositories
├── build.gradle.kts                  root: applies the layer-rule check only
├── gradle.properties                 build flags (02 §4)
├── gradle/
│   ├── libs.versions.toml            version catalog (02 §3)
│   ├── verification-metadata.xml     dependency checksums and signatures (07 §11)
│   └── wrapper/                      Gradle 9.9.3 wrapper
├── gradlew, gradlew.bat
├── build-logic/                      included build with convention plugins (02 §2)
│   ├── settings.gradle.kts
│   └── convention/
│       ├── build.gradle.kts
│       └── src/main/kotlin/          one file per convention plugin
│
├── app/                              :app
├── core/                             :core
├── engine/
│   ├── terminal/                     :engine:terminal
│   ├── terminal-view/                :engine:terminal-view
│   ├── pty/                          :engine:pty            (only module with native code)
│   └── shell/                        :engine:shell
├── data/
│   ├── database/                     :data:database
│   ├── storage/                      :data:storage
│   ├── settings/                     :data:settings
│   └── logs/                         :data:logs
├── platform/
│   ├── security/                     :platform:security
│   ├── services/                     :platform:services
│   ├── notifications/                :platform:notifications
│   └── android-integration/          :platform:android-integration
├── feature/
│   ├── file-manager/                 :feature:file-manager
│   ├── package-manager/              :feature:package-manager
│   ├── plugin-system/                :feature:plugin-system
│   ├── backup/                       :feature:backup
│   ├── updater/                      :feature:updater
│   └── analytics/                    :feature:analytics
├── ui/
│   ├── theme/                        :ui:theme
│   └── app-shell/                    :ui:app-shell
├── sdk/
│   └── plugin-api/                   :sdk:plugin-api        (published to Maven for plugin authors)
├── testing/                          :testing               (test fixtures, conformance vectors)
└── benchmark/                        :benchmark             (Macrobenchmark + baseline profiles, Phase 13)
```

`:benchmark` is a test-only module (`com.android.test`) added here because the rendering budgets in architecture 05 §9 must be measured on the device; it ships nothing.

The package recipes (fork of termux-packages, `vertex-exec` shim, `vertex-tools`, bootstrap builds) live in a **separate repository** (`vertex-packages`, ADR-008), because termux-packages is large and builds on a different toolchain. This repository only consumes its bootstrap archive.

## 2. Standard module layout

Every Android library module has this shape. Folders are omitted when a module has nothing in them.

```
<module>/
├── build.gradle.kts                  applies convention plugins + declares dependencies only
├── consumer-rules.pro                R8 rules this module needs in the final app
└── src/
    ├── main/
    │   ├── AndroidManifest.xml       only when the module declares components or permissions
    │   ├── kotlin/com/vertex/terminal/<area>/<module>/
    │   │   ├── api/                  public types (the only package other modules import)
    │   │   ├── internal/             implementations (Kotlin `internal`)
    │   │   ├── di/                   Hilt module(s)
    │   │   └── ui/                   ViewModels + Composables (feature and ui modules only)
    │   ├── res/                      strings, drawables (feature and ui modules only)
    │   ├── aidl/                     binder contracts (sdk:plugin-api only)
    │   ├── proto/                    protobuf schemas (data:settings only)
    │   └── cpp/                      native sources (engine:pty only)
    ├── test/kotlin/…                 JVM unit tests (JUnit, coroutines-test)
    └── androidTest/kotlin/…          instrumentation and Compose UI tests
```

Pure Kotlin/JVM modules (`:core`, `:engine:terminal`) have `src/main/kotlin` and `src/test/kotlin` only: no manifest, no resources, no `androidTest`.

## 3. Module-specific contents

### `:app`
```
app/
├── build.gradle.kts
├── proguard-rules.pro
└── src/main/
    ├── AndroidManifest.xml           application, MainActivity (multi-instance, resizable, configChanges),
    │                                 services, permissions, Documents provider, no backup
    ├── kotlin/com/vertex/terminal/
    │   ├── VertexApplication.kt      Hilt application root
    │   ├── MainActivity.kt           single activity, hosts :ui:app-shell
    │   └── di/AppBindings.kt         cross-feature wiring (architecture 03 rule 2)
    └── res/
        ├── mipmap-*/                 launcher icons
        ├── values/strings.xml        app_name = Vertex, tagline = Terminal Without Limits
        └── xml/                      data_extraction_rules.xml (exclude all), network_security_config.xml,
                                      file_paths.xml, shortcuts.xml
```

### `:engine:pty`
```
engine/pty/src/main/
├── cpp/
│   ├── CMakeLists.txt                builds libvertex-pty.so, 16 KB max page size, BTI/PAC, FORTIFY, RELRO
│   ├── pty_spawn.c / .h              ptmx open, fork, exec, status pipe (architecture 04 §3)
│   ├── pty_control.c / .h            window size, signals
│   ├── pidfd_reaper.c / .h           pidfd open, poll, waitid
│   └── jni_bridge.c                  JNI registration only; no logic
└── kotlin/com/vertex/terminal/engine/pty/
    ├── api/                          PtySpawner, PtyProcess, LaunchSpec, SpawnError, WindowSize
    ├── internal/                     NativePty (JNI declarations), PtySpawnerImpl, ProcessReaper
    └── di/
```

### `:data:database`
```
data/database/
├── schemas/com.vertex.terminal.data.database.VertexDatabase/   exported Room schemas, one JSON per version (committed)
└── src/main/kotlin/com/vertex/terminal/data/database/
    ├── api/                          VertexDatabaseAccess, VertexDatabaseFactory, model/, store/
    ├── internal/                     VertexDatabase, VertexMigrations (no destructive fallback), mappers
    ├── internal/entity/              entities: profile (+ environment), session, repository, package_index_cache,
    │                                 package_transaction, plugin, capability_grant, audit_event
    ├── internal/dao/                 Room DAOs
    ├── internal/store/               store implementations
    └── di/
```

### `:data:settings`
```
data/settings/src/main/
├── proto/vertex_settings.proto       typed preferences schema
└── kotlin/com/vertex/terminal/data/settings/{api,internal,di}/
```

### `:sdk:plugin-api`
```
sdk/plugin-api/src/main/
├── aidl/com/vertex/terminal/plugin/api/
│   ├── IVertexPluginHost.aidl        host side: capability-checked calls
│   ├── IVertexPlugin.aidl            plugin side: commands, lifecycle
│   └── *.aidl parcelables            PluginInfo, CommandRequest, CommandResult
└── kotlin/com/vertex/terminal/plugin/api/
    ├── Capability.kt                 capability names (architecture 07 §5)
    ├── PluginManifestKeys.kt         manifest meta-data keys
    └── PluginApiVersion.kt
```

### `:feature:package-manager`
```
feature/package-manager/
├── bootstrap.properties              bootstrap version, download URL, SHA-256 (no binary in git)
└── src/main/
    ├── assets/                       bootstrap-aarch64.zip, placed here by a verified download task at build time,
    │                                 stored uncompressed in the APK; git-ignored
    └── kotlin/com/vertex/terminal/feature/packages/{api,internal,di,ui}/
```

### `:testing`
```
testing/src/main/
├── kotlin/com/vertex/terminal/testing/   coroutine test rule, PTY test helpers, temp prefix builder
└── resources/vt-conformance/             vttest/esctest-derived input→expected-screen vectors
```

## 4. Generated, ignored and local-only paths

| Path | Why ignored |
|------|-------------|
| `build/`, `.gradle/`, `.kotlin/` | Build outputs |
| `local.properties` | SDK/NDK paths on each machine |
| `feature/package-manager/src/main/assets/bootstrap-*.zip` | Downloaded and verified at build time |
| `*.keystore`, `*.jks` | Signing keys never committed (already ignored) |
| `.idea/` | Already ignored; shared code style lives in `.editorconfig` |

Room schema JSON under `data/database/schemas/` **is** committed so migrations are reviewable and testable.
