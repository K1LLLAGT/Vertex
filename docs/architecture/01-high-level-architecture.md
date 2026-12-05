# 01 — High-Level Architecture

## 1. Purpose and quality goals

Vertex gives a user on a Galaxy S24 Ultra a Linux-like userland (shell, packages, developer tools) inside one Android app, with a terminal that is fast on a 120 Hz AMOLED panel and first-class in Samsung DeX.

Quality goals, in priority order when they conflict:

1. **Security**: never weaker than the Android app sandbox; plugins and packages are verified; secrets never leave Keystore-protected storage.
2. **Correctness of the terminal**: xterm-compatible behaviour for real tools (vim, tmux, htop, ssh, less).
3. **Responsiveness**: keystroke-to-glyph under one frame (8.3 ms at 120 Hz) on the render path; no jank under heavy output.
4. **Battery**: zero work when nothing changes on screen and no process is producing output.
5. **Maintainability**: modules independently testable, loosely coupled, SOLID (DEVELOPMENT_RULES.md).

## 2. Layered view

```mermaid
flowchart TB
  subgraph Presentation["Presentation layer (Compose, M3, MVVM)"]
    UI[ui: screens, navigation, ViewModels]
    THEME[theme: AMOLED design system]
    TV[terminal-view: Compose host for the renderer]
  end
  subgraph Domain["Domain layer (pure Kotlin use cases + interfaces)"]
    SESS[Session orchestration]
    PKGD[Package operations]
    FILED[File operations]
    PLUGD[Plugin operations]
    SECD[Policy decisions]
  end
  subgraph Engine["Engine layer (performance-critical, Android-light)"]
    EMU[terminal: VT parser + screen model]
    PTY[pty: native PTY + process spawn]
    SHELL[shell: environment, profiles, launch]
  end
  subgraph Data["Data layer (repositories)"]
    DB[(database: Room)]
    STORE[storage: prefix + file system]
    SET[settings: DataStore]
    LOG[logs]
  end
  subgraph Platform["Android integration layer"]
    SVC[services: foreground session service]
    NOTIF[notifications]
    INTEG[android-integration: DeX, intents, SAF, clipboard, share]
  end
  Presentation --> Domain
  Domain --> Engine
  Domain --> Data
  Platform --> Domain
  Engine -. no upward deps .-> Data
```

Rules: Presentation never touches Engine or Data directly except `terminal-view`, which reads the immutable screen snapshot exposed by `terminal` (05). Domain modules are plain Kotlin/JVM where possible so they test without Robolectric.

## 3. Runtime topology

```mermaid
flowchart LR
  subgraph APP["Process: com.vertex (single app process, v1)"]
    ACT[MainActivity\nmulti-instance for DeX] -->|binds| FGS[SessionService\nforeground]
    FGS --> SM[SessionManager]
    SM --> S1[Session 1\nemulator + PTY master fd]
    SM --> S2[Session N]
    PKS[PackageService\nCLI bridge socket]
    PLH[PluginHost\nbinder clients]
  end
  S1 -->|fork/exec via JNI| SH1[shell process\nuid = app uid]
  SH1 --> CH1[child processes]
  CLI[vertex-tools CLI\ninside a session] -->|AF_UNIX socket, app-private dir\nSO_PEERCRED uid check| PKS
  PL1[Plugin APK\nseparate uid] -->|AIDL, signature + capability checked| PLH
```

* **One app process** owns sessions. Shells and their children are forked from it and share the app UID and SELinux domain (`untrusted_app`). A split `:session` process was considered and rejected for v1 (ADR-006): the screen model would have to cross a process boundary every frame.
* **SessionService** is a foreground service (declared `specialUse` for forward compatibility; with targetSdk 28 no service type is enforced, see ADR-002) started when the first session opens and stopped when the last one exits. It keeps shells alive while the UI is in the background.
* **Activities are multi-instance** so DeX users can open several windows, each attached to any session.
* **CLI bridge**: commands typed in the shell (`vertex-open`, `vertex-clipboard`, `vertex-setup-storage`, 06 §5) reach Kotlin services over a Unix socket in an app-private directory (07 §7). The server checks the peer UID equals the app UID. Package management itself is plain `pkg`/`apt` inside the prefix.

## 4. Primary data flows

**Keystroke to screen**
1. Compose key event or IME commit → `terminal-view` input mapper → byte sequence (05 §6).
2. Bytes written to the PTY master fd on the session's writer coroutine.
3. Shell output read on the session's reader (blocking read on a dedicated IO thread, 64 KiB buffer).
4. Bytes fed to the VT parser on the session's single-threaded "emulator" dispatcher; screen model mutated, dirty rows marked.
5. A frame request is posted; at the next vsync the renderer takes a snapshot of dirty rows and draws.

**Package install**: in a shell, `pkg install x` is Termux-compatible apt/dpkg working directly on the prefix. From the UI, `PackageService` runs apt non-interactively and streams progress; dpkg's database stays the single source of truth (06).

**Plugin call**: plugin APK binds `PluginHostService` → signature and capability check → audited call → result (07).

## 5. Resource model derived from the device profile

| Resource | Budget | Reason |
|----------|--------|--------|
| Java heap | stay well under `heapgrowthlimit` 256 MB; no `largeHeap` | Scrollback and glyph caches live in direct/native buffers, not the Java heap |
| Scrollback | default 20 000 lines per session, user-configurable, global cap 256 MB across sessions | ~4.5 Gi free with zram already half used; Android 17 memory limiter kills outliers. Exits are detected with `ApplicationExitInfo` (`REASON_MEMORY_LIMITER` on 37.2+) and surfaced to the user on next launch |
| Threads per session | 1 reader (blocking IO), 1 emulator (shared pool, max = 4), writer on IO dispatcher | 8 cores but only 1 X4 + 5 A720 are fast; avoid contending with the render thread |
| Render | 1 frame per vsync only when dirty; ADPF `PerformanceHintManager` session for the UI and render threads | Lets the scheduler keep the work on A720/X4 cores during bursts and drop to A520 when idle |
| Wakelock | none by default; optional partial wakelock per session, user-enabled, shown in the notification | Battery goal |
| Child processes | warn at 24 live descendants, hard guidance at 32 | Android phantom-process killer (enabled on this device) kills beyond 32 across apps (04 §7) |

## 6. Cross-cutting concerns

* **Dependency injection**: Hilt (ADR-004). Every module exposes interfaces; implementations are bound in that module's Hilt module.
* **Concurrency**: Coroutines, `StateFlow` for UI state, `SharedFlow` for one-shot events (CODING_STANDARDS.md). Engine threads are explicit (single-thread dispatchers), never `Dispatchers.Default` for parser work.
* **State**: immutable UI state objects; the only large mutable structure (screen buffer) is confined to its emulator thread and published as snapshots.
* **Errors**: typed `Result`-style outcomes at module boundaries; no exceptions across module APIs except programmer errors.
* **Logging**: `logs` module, structured, ring-buffered, redacts paths under the home directory and anything tagged secret; nothing leaves the device unless the user exports it.
* **Analytics**: local-only, opt-in, aggregated counters (crash counts, render frame-time percentiles). No network transport in v1 (ADR-010).
* **Testing hooks**: every engine module has a pure-Kotlin core testable with JUnit; PTY has instrumentation tests on device; UI uses Compose testing (Phase 13).

## 7. What is deliberately out of scope for v1

* Root features, Magisk modules, or anything needing `su`.
* 32-bit packages (device has no 32-bit ABI).
* A cloud account or sync service.
* Running x86 binaries / emulation.
