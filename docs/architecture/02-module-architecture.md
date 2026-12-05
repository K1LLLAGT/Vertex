# 02 — Module Architecture

Every module listed in MODULES.md exists. Four modules are added, each for a stated reason. Modules are grouped by layer through their Gradle path so the dependency rules in 03 can be enforced by path.

## 1. Module map

| Gradle path | From MODULES.md | Type | Responsibility |
|-------------|-----------------|------|----------------|
| `:app` | (app) | Android application | Entry point, Hilt root, manifest, wires modules together. No business logic |
| `:core` | core | Kotlin/JVM | Outcome/error types, coroutine dispatcher qualifiers, clock and ID abstractions, byte and text utilities shared by all layers |
| `:engine:terminal` | terminal | Kotlin/JVM | VT/ANSI parser, terminal state machine, screen and scrollback model, character width tables. No Android imports |
| `:engine:terminal-view` | **added** | Android library | Renderer (glyph atlas, row drawing), Compose host, gesture/keyboard/mouse input mapping, selection. Split from `terminal` so the emulator stays JVM-testable and reusable |
| `:engine:pty` | pty | Android library + NDK | Opening `/dev/ptmx`, forking and exec of the child, window-size changes, signals, wait status. Thin JNI over a small C layer |
| `:engine:shell` | shell | Android library | Session launch specifications: environment, login shell resolution, profiles, working directory, exec shim injection (04 §4) |
| `:data:database` | database | Android library | Room database, DAOs, entities, migrations for sessions, profiles, packages, plugins, audit log |
| `:data:storage` | storage | Android library | The Linux prefix and home directory layout, path policy, SAF bridges, file I/O primitives used by file manager and package manager |
| `:data:settings` | settings | Android library | User preferences on Jetpack DataStore (Proto), typed settings repository exposed as `StateFlow` |
| `:data:logs` | logs | Android library | Structured app log, ring buffer, redaction, export. Not the terminal output |
| `:platform:security` | security | Android library | Keystore-backed key management, AEAD encryption, signature verification, permission audit log, policy engine (07) |
| `:platform:services` | services | Android library | `SessionService` (foreground), `PackageService` CLI bridge, `PluginHostService`; process lifetime and binding |
| `:platform:notifications` | notifications | Android library | Channels, the persistent session notification, command-finished and bell notifications |
| `:platform:android-integration` | **added** (ARCHITECTURE_GOALS #11) | Android library | DeX and multi-window, external keyboard capability detection, clipboard, share and open-with intents, `vertex` CLI commands that touch Android |
| `:feature:file-manager` | file-manager | Android library | File browsing of home, prefix and SAF trees; operations; presentation (ViewModels + screens) |
| `:feature:package-manager` | package-manager | Android library | Bootstrap installer and repair, repository configuration, apt driver for UI operations, index cache and search, update checks, plus its UI (06) |
| `:feature:plugin-system` | plugin-system | Android library | Plugin discovery, approval, capability grants, binder host, plugin UI (07 §5) |
| `:feature:backup` | backup | Android library | Encrypted backup and restore of home, prefix manifest and settings |
| `:feature:updater` | updater | Android library | App update channel (Play in-app updates or signed self-update, ADR-009) and package update notifications |
| `:feature:analytics` | analytics | Android library | Local-only, opt-in metrics (frame times, crash counts) for in-app diagnostics |
| `:ui:theme` | theme | Android library | M3 design system: AMOLED true-black scheme, dynamic colour option, terminal colour palettes, typography including terminal fonts |
| `:ui:app-shell` | ui | Android library | App shell: navigation, terminal screen, session tabs and drawer, settings screens, DeX layout |
| `:sdk:plugin-api` | **added** | Android library, published | Stable AIDL contracts, capability names and versioning for third-party plugin authors. Versioned independently |
| `:testing` | **added** | Android library, test-only | Shared fakes are *not* placed here (rules forbid mocks unless asked); it holds test fixtures, VT conformance vectors, and coroutine test rules |

## 2. Inside a module

Every non-trivial module follows the same internal shape so a reader always knows where to look:

```
<module>/
  api/        public interfaces, models, Hilt-visible types (the only package other modules import)
  internal/   implementations, marked `internal`
  di/         Hilt module binding api → internal
  ui/         (feature modules only) ViewModels and Composables
```

* Kotlin `internal` visibility plus explicit API mode (`-Xexplicit-api=strict`) keeps the public surface intentional.
* Public APIs carry KDoc (CODING_STANDARDS.md).
* Feature modules own their own Room DAOs through interfaces defined in `:data:database`; they never reach another feature's tables.

## 3. Key module contracts (described, not coded)

**`:engine:terminal`**
* Accepts bytes, emits nothing synchronous to the UI. Exposes: write-input-bytes, feed-output-bytes, resize, current snapshot, title/bell/clipboard (OSC 52) events as a flow.
* Owns scrollback in a packed, off-heap ring buffer (05 §3).

**`:engine:pty`**
* Spawn a process given an executable path, argv, envp, cwd and initial window size; returns a handle with the master fd, pid, and an exit-status future.
* Resize (TIOCSWINSZ), send signal to the foreground process group, close.
* No knowledge of shells, environments, or packages.

**`:engine:shell`**
* Turns a *profile* (stored in Room) into a launch specification for `pty`: which shell, environment, `LD_PRELOAD` exec shim, cwd, login flag.
* Knows about the prefix layout from `:data:storage`.

**`:platform:services` — SessionManager**
* Creates, lists, attaches, detaches and kills sessions. A session = emulator + PTY handle + metadata. Sessions outlive activities, not the process.
* Persists session *descriptions* (profile, cwd, title) to Room so the session list can be restored after a process death. Running processes cannot be restored; the UI states this honestly.

**`:feature:package-manager`** — wraps apt/dpkg rather than reimplementing them; see 06.

**`:platform:security`** — see 07.

## 4. Data ownership

| Data | Store | Owner module |
|------|-------|--------------|
| Session descriptions, profiles | Room `sessions`, `profiles` | `:platform:services` via `:data:database` |
| Installed packages | dpkg database in `$PREFIX/var/lib/dpkg` (source of truth) | apt/dpkg; read by `:feature:package-manager` |
| Repositories, index cache, operation history | Room `repositories`, `package_index_cache`, `package_transactions` | `:feature:package-manager` |
| Plugins and grants | Room `plugins`, `capability_grants` | `:feature:plugin-system` |
| Permission/security audit log | Room `audit_events` (append-only, size-capped) | `:platform:security` |
| User preferences | Proto DataStore | `:data:settings` |
| Secrets (SSH key passphrases, backup keys, repo pins) | Keystore-wrapped AEAD blobs in `no_backup` dir | `:platform:security` |
| Linux prefix and home | Files under app-private credential-encrypted storage | `:data:storage` |
| Scrollback | Memory only (optional encrypted session transcript export) | `:engine:terminal` |

Room is used for structured, queryable app data. It is not used for terminal content or for file contents.
