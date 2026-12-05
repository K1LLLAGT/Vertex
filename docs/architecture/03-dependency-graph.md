# 03 — Dependency Graph

## 1. Module dependency graph

Arrows point from a module to what it depends on. Only `api` packages are visible across an arrow.

```mermaid
flowchart TB
  app[":app"]

  subgraph ui["UI"]
    uishell[":ui:app-shell"]
    theme[":ui:theme"]
  end

  subgraph feature["Features"]
    fm[":feature:file-manager"]
    pm[":feature:package-manager"]
    ps[":feature:plugin-system"]
    bk[":feature:backup"]
    up[":feature:updater"]
    an[":feature:analytics"]
  end

  subgraph platform["Platform"]
    svc[":platform:services"]
    notif[":platform:notifications"]
    integ[":platform:android-integration"]
    sec[":platform:security"]
  end

  subgraph engine["Engine"]
    tv[":engine:terminal-view"]
    term[":engine:terminal"]
    pty[":engine:pty"]
    shell[":engine:shell"]
  end

  subgraph data["Data"]
    db[":data:database"]
    st[":data:storage"]
    set[":data:settings"]
    logs[":data:logs"]
  end

  core[":core"]
  sdk[":sdk:plugin-api"]

  app --> uishell & fm & pm & ps & bk & up & an & svc & integ

  uishell --> theme & tv & svc & set & integ & fm & pm & ps & bk & up & an
  fm --> theme & st & sec
  pm --> theme & st & db & sec & svc
  ps --> theme & db & sec & sdk
  bk --> theme & st & db & sec & set
  up --> theme & sec & set
  an --> set & logs

  svc --> term & pty & shell & db & notif & set
  integ --> st & set
  notif --> core
  sec --> db & logs

  tv --> term & theme
  shell --> pty & st & set
  term --> core
  pty --> core

  db --> core
  st --> core
  set --> core
  logs --> core
  sdk
```

`:data:logs` and `:core` are allowed everywhere; edges to them are omitted except where they are the only dependency.

## 2. Rules

1. **Layer direction**: `app → ui → feature → platform → engine → data → foundation`, where foundation is `:core`, `:ui:theme` (the design system every drawing module uses) and `:sdk:plugin-api`. A module may depend on any lower layer, never on a higher one. Inside the platform, engine and data layers a sibling edge is allowed when it keeps the graph acyclic (for example `services → notifications`); inside the feature layer it is never allowed.
2. **No feature-to-feature edges.** If two features must interact (for example backup needs the package list), the contract lives in a lower module (`:data:database` DAO interface or a `:platform` interface) and `:app` wires it.
3. **Engine purity**: `:engine:terminal` and `:core` are Kotlin/JVM modules with no Android dependency, so the VT conformance suite runs on the JVM in seconds.
4. **`:engine:pty` knows nothing of shells or packages**; `:engine:shell` knows nothing of the UI.
5. **`:sdk:plugin-api` depends on nothing in Vertex.** It is published for third parties, so it cannot leak internal types.
6. **Cycles are build failures.** Enforced with the Gradle module-graph assertion plugin (or an equivalent custom task, decided in Phase 2) using the layer table above, run in CI (Phase 14).
7. **`api` vs `implementation`**: a module re-exports (`api(...)`) another only when its public types expose that module's types. Default is `implementation`.

## 3. Build-order consequences

* The longest chain is `app → ui:app-shell → engine:terminal-view → engine:terminal → core` (5 deep). Engine modules compile early and in parallel, keeping incremental builds fast.
* `:engine:pty` is the only module with native code (CMake, NDK). Isolating it means JNI rebuilds do not invalidate Kotlin-only modules.

## 4. Third-party dependency policy

| Need | Choice | Notes |
|------|--------|-------|
| DI | Hilt | ADR-004 |
| DB | Room (KSP) | Per stack |
| Preferences | DataStore (Proto) | Typed, async, no SharedPreferences |
| Serialization | kotlinx.serialization | Repo indexes, plugin manifests |
| HTTP | OkHttp | Package downloads; certificate transparency is on by default on Android 17 |
| Crypto | Android Keystore + Conscrypt (platform) + Tink for AEAD and Ed25519 | `androidx.security:security-crypto` is deprecated and not used |
| Compression | zstd and xz via small native or pure-Java decoders | For package archives (06) |
| Testing | JUnit, kotlinx-coroutines-test, Compose UI test, AndroidX Test | Per CODING_STANDARDS.md |

Every third-party library is pinned in a Gradle version catalog and reviewed for licence compatibility once the Vertex licence is chosen (ADR-011).
