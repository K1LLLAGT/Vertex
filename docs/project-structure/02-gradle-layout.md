# Phase 2 — 02 Gradle Module Layout

## 1. Toolchain (ADR-019)

| Item | Version / setting | Note |
|------|-------------------|------|
| Gradle | 9.9.3 (wrapper) | AGP 9.5 needs at least 9.6 |
| Android Gradle Plugin | 9.5.x | Built-in Kotlin and the new DSL are on by default; `org.jetbrains.kotlin.android` is not applied |
| Kotlin | Bundled with AGP (2.2.10 or later), K2 compiler | Pure JVM modules apply `org.jetbrains.kotlin.jvm` at the same version |
| JDK | 21 toolchain | AGP needs ≥ 17 |
| Annotation processing | KSP only (Room, Hilt) | kapt is incompatible with built-in Kotlin |
| compileSdk / targetSdk / minSdk | 37 / 28 / 34 | ADR-002 |
| NDK | r28 (28.2.13676358) | 16 KB page alignment by default |
| CMake | 3.31 | `:engine:pty` only |
| ABI filter | `arm64-v8a` only | Device has no 32-bit ABI |

All exact versions are pinned in the catalog when Phase 3 creates the files.

## 2. Convention plugins (`build-logic/convention`)

Module build files only apply convention plugins and list dependencies. All shared configuration lives here, once.

| Plugin ID | Applies | Configures |
|-----------|---------|------------|
| `vertex.jvm.library` | Kotlin JVM | JDK 21 toolchain, explicit API mode, JUnit 5 |
| `vertex.android.library` | `com.android.library` | compileSdk 37, minSdk 34, arm64-only, explicit API mode, Java 21 bytecode, lint baseline, test options |
| `vertex.android.library.compose` | above + Compose compiler plugin | Compose BOM, Compose lint checks, Compose UI test deps |
| `vertex.android.feature` | library + compose + hilt | Adds `:core`, `:ui:theme`, lifecycle/ViewModel/Hilt-navigation deps every feature uses |
| `vertex.android.application` | `com.android.application` | applicationId `com.vertex.terminal`, targetSdk 28, no debug suffix (ADR-018), R8, release signing from CI-provided properties, `noCompress` for the bootstrap zip, disables the `ExpiredTargetSdkVersion` lint check with a written justification (ADR-002) |
| `vertex.android.hilt` | Hilt + KSP | Hilt compiler on KSP |
| `vertex.android.room` | Room plugin + KSP | Schema export to `schemas/`, Room testing dep |
| `vertex.android.native` | — (used with library) | NDK version, CMake path, `-Wl,-z,max-page-size=16384`, `-mbranch-protection=standard`, `-fstack-protector-strong`, `-D_FORTIFY_SOURCE=2`, full RELRO; strips debug symbols in release but keeps them for crash symbolication |
| `vertex.android.test` | `com.android.test` | For `:benchmark` |
| `vertex.publish` | `maven-publish` | `:sdk:plugin-api` publishing coordinates `com.vertex.terminal:plugin-api` |
| `vertex.layer-rules` | root project only | Fails the build when a dependency breaks the layer rules (§6) |

## 3. Version catalog (`gradle/libs.versions.toml`)

Groups and the library aliases each will contain (versions pinned in Phase 3):

| Group | Aliases |
|-------|---------|
| Build plugins | `android-application`, `android-library`, `android-test`, `kotlin-jvm`, `compose-compiler`, `ksp`, `hilt`, `room`, `protobuf`, `kotlin-serialization` |
| Kotlin | `kotlinx-coroutines-core`, `kotlinx-coroutines-android`, `kotlinx-coroutines-test`, `kotlinx-serialization-json` |
| AndroidX core | `androidx-core-ktx`, `androidx-activity-compose`, `androidx-lifecycle-runtime-compose`, `androidx-lifecycle-viewmodel-compose`, `androidx-lifecycle-service`, `androidx-navigation-compose`, `androidx-window` (DeX/large screen), `androidx-work-runtime` |
| Compose | `compose-bom`, `compose-ui`, `compose-foundation`, `compose-material3`, `compose-material3-adaptive`, `compose-ui-tooling`, `compose-ui-test-junit4` |
| DI | `hilt-android`, `hilt-compiler`, `hilt-navigation-compose`, `hilt-work` |
| Data | `room-runtime`, `room-ktx`, `room-compiler`, `room-testing`, `datastore`, `protobuf-kotlin-lite` |
| Network | `okhttp`, `okhttp-tls` |
| Security | `tink-android`, `androidx-biometric` |
| Compression | `zstd-jni` or a pure-Kotlin decoder, `xz` (decided in Phase 9, MIT-compatible only) |
| Testing | `junit`, `junit5`, `androidx-test-runner`, `androidx-test-rules`, `androidx-test-ext-junit`, `androidx-benchmark-macro`, `androidx-profileinstaller` |

Every entry must be MIT-compatible (ADR-011). `gradle/verification-metadata.xml` records checksums for all of them.

## 4. `gradle.properties`

| Property | Value | Reason |
|----------|-------|--------|
| `org.gradle.jvmargs` | 4 GB heap, UTF-8 | 25 modules; KSP and R8 |
| `org.gradle.parallel` | true | Engine and data modules compile in parallel |
| `org.gradle.caching` | true | Local and CI build cache |
| `org.gradle.configuration-cache` | true | Faster repeated builds |
| `android.useAndroidX` | true | |
| `android.nonTransitiveRClass` | true (AGP default) | Each module sees only its own resources |
| `kotlin.code.style` | official | |

## 5. `settings.gradle.kts`

* `pluginManagement` includes `build-logic` and declares `google()`, `mavenCentral()`, `gradlePluginPortal()`.
* `dependencyResolutionManagement` uses `FAIL_ON_PROJECT_REPOS`, so no module declares its own repositories.
* `enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")`, so modules depend on `projects.engine.pty` rather than strings.
* Root project name `Vertex`; the 25 modules in 01 §1 are included explicitly.

## 6. Per-module plugins and dependencies

`impl` = `implementation`, `api` = re-exported. `:core` and `:data:logs` are available to every module and are not repeated below unless re-exported.

| Module | Convention plugins | Project dependencies |
|--------|-------------------|----------------------|
| `:app` | application, hilt, compose | impl: `:ui:app-shell`, all `:feature:*`, `:platform:services`, `:platform:android-integration`, `:platform:security`, `:data:database` |
| `:core` | jvm.library | — |
| `:engine:terminal` | jvm.library | api: `:core` |
| `:engine:terminal-view` | library.compose | api: `:engine:terminal`; impl: `:ui:theme` |
| `:engine:pty` | library, native, hilt | impl: `:core` |
| `:engine:shell` | library, hilt | api: `:engine:pty`; impl: `:data:storage`, `:data:settings` |
| `:data:database` | library, room, hilt | impl: `:core` |
| `:data:storage` | library, hilt | impl: `:core` |
| `:data:settings` | library, hilt (+ protobuf) | impl: `:core` |
| `:data:logs` | library, hilt | impl: `:core` |
| `:platform:security` | library, hilt | impl: `:data:database`, `:data:logs` |
| `:platform:notifications` | library, hilt | impl: `:core` (notification icons and colours are its own resources, so it never reaches up to `:ui:theme`) |
| `:platform:services` | library, hilt | api: `:engine:terminal`; impl: `:engine:pty`, `:engine:shell`, `:data:database`, `:data:settings`, `:platform:notifications` |
| `:platform:android-integration` | library, hilt | impl: `:data:storage`, `:data:settings` |
| `:feature:file-manager` | feature | impl: `:data:storage`, `:platform:security` |
| `:feature:package-manager` | feature | impl: `:data:storage`, `:data:database`, `:platform:security`, `:platform:services` |
| `:feature:plugin-system` | feature | impl: `:sdk:plugin-api`, `:data:database`, `:platform:security` |
| `:feature:backup` | feature | impl: `:data:storage`, `:data:database`, `:data:settings`, `:platform:security` |
| `:feature:updater` | feature | impl: `:data:settings`, `:platform:security` |
| `:feature:analytics` | feature | impl: `:data:settings`, `:data:logs` |
| `:ui:theme` | library.compose | — |
| `:ui:app-shell` | library.compose, hilt | impl: `:ui:theme`, every `:feature:*` (to place their screens in navigation), `:engine:terminal-view`, `:platform:services`, `:platform:android-integration`, `:data:settings` |
| `:sdk:plugin-api` | library, publish | none (rule 5: depends on nothing in Vertex) |
| `:testing` | library | api: `:core`, coroutines-test, JUnit |
| `:benchmark` | test | target: `:app` |

## 7. Layer rule enforcement

The `vertex.layer-rules` plugin assigns each project a layer from its path prefix:

| Path prefix | Layer rank |
|-------------|-----------|
| `:app` | 7 |
| `:ui:` (except `:ui:theme`) | 6 |
| `:feature:` | 5 |
| `:platform:` | 4 |
| `:engine:` | 3 |
| `:data:` | 2 |
| `:core`, `:ui:theme`, `:sdk:` | 1 (foundation: the design system is used by every module that draws UI, so it sits at the bottom with `:core`) |
| `:testing`, `:benchmark` | test-only, may depend on anything, nothing may depend on them except through test configurations |

At configuration time it fails the build if any `implementation`/`api` project dependency points to a higher rank, or between two `:feature:` projects. Cycles already fail in Gradle. The check runs in every build, locally and in CI, so a violation cannot merge.

## 8. Build types

| Build type | Purpose | Settings |
|------------|---------|----------|
| `debug` | Development on the S24 Ultra | Same application ID, debuggable, no R8, debug signing key |
| `release` | Sideloaded distribution | R8 full mode, resource shrinking, release key from CI secrets, native symbols uploaded to the release artifact |
| `benchmark` | Macrobenchmark and baseline profiles | Release-like, signed with debug key, profileable |

No product flavors: there is one distribution channel (sideload) and one ABI.
