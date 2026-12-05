# 08 — Architecture Decision Records

Status key: **Accepted** (decided by Greg, approved with Phase 1, or forced by an accepted decision), **Proposed** (recommended in Phase 2; accepted when Greg approves Phase 2), **Open** (needs Greg's choice before the phase named).

## Still open

| ADR | Question | Needed before | Recommendation |
|-----|----------|---------------|----------------|
| 008 | Where the package repository and its CI builders are hosted | Phase 9 | GitHub Actions to build, GitHub Releases or an object store with a CDN to host, recipes in a separate `vertex-packages` repository |

## Records

### ADR-001 Follow MASTER_PROMPT.md's 15 phases — Accepted
MASTER_PROMPT.md and instructions.txt disagree (15 vs 12 phases). Greg asked to follow MASTER_PROMPT.md exactly, so Testing (13), CI/CD (14) and Deployment (15) are separate phases.

### ADR-002 SDK levels: minSdk 34, targetSdk 28, compileSdk 37 — Accepted
*Context*: Greg chose sideload-only distribution. The device runs Android 17 (SDK 37), not Android 14 as the planning docs say; its first API level is 34. Android 17 installs apps that target API 24 or higher.
*Decision*: targetSdk 28 so binaries execute from app data (04). compileSdk 37 to use current APIs at runtime behind version checks. minSdk 34 keeps the Android 14 floor from the docs.
*Consequences*: Play distribution is impossible without redesign (ADR-003 fallback). Post-28 target-gated hardening is adopted voluntarily (07 §3). Users may see an "older Android version" notice at install.

### ADR-003 Execution model: direct exec, linker64 fallback prepared — Accepted
Packages run directly from `$PREFIX/bin`. An `LD_PRELOAD` exec shim handles shebangs now and can route exec through `/system/bin/linker64` if a future Android blocks direct exec (04 §4.3).

### ADR-004 Dependency injection: Hilt — Accepted (Phase 1 approval, 2026-12-05)
Standard for Android, compile-time graph validation, first-class support for ViewModels, WorkManager and services. Koin was considered (runtime resolution, weaker compile-time checks).

### ADR-005 Application ID: `com.vertex.terminal` — Accepted (Greg, 2026-12-05)
Every package binary embeds `/data/data/com.vertex.terminal/files/usr`. Changing the ID later means rebuilding the entire repository and breaking every user's install, so it is fixed from now on. It is also the root Kotlin package and the `:app` namespace.

### ADR-006 Single app process for v1 — Accepted (Phase 1 approval, 2026-12-05)
A separate `:session` process would protect shells from UI crashes but forces the screen model across a process boundary every frame (shared memory and binder plumbing). v1 keeps one process with a foreground service. Revisit if UI-crash-induced session loss shows up in diagnostics.

### ADR-007 Own terminal emulator core, not a fork of Termux's — Accepted (Phase 1 approval, 2026-12-05)
Reasons in 05 §10 (off-heap scrollback, snapshot publishing, synchronized output, Kitty keyboard, grapheme clusters). Cost: more Phase 4 work and a conformance suite. Alternative: fork Termux's Apache-2.0 `terminal-emulator` for a faster start and refactor later (permitted under MIT with its notice kept, ADR-011).

### ADR-008 Package repository hosting and scope — Open
v1 publishes the bootstrap plus the most-used developer packages; the rest follows as CI capacity allows. Building all of termux-packages for aarch64 is many hours of CI per full rebuild, so hosting and builder choice matter for cost.

### ADR-009 App updates: signed self-updater — Accepted (Phase 1 approval, 2026-12-05)
No Play Store, so `:feature:updater` checks a signed release manifest (GitHub Releases by default), verifies certificate continuity, and installs through the system package installer. The same APKs also work with Obtainium/F-Droid-style clients.

### ADR-010 Analytics local-only and opt-in — Accepted (Phase 1 approval, 2026-12-05)
`:feature:analytics` exists (MODULES.md) but sends nothing off-device in v1. Metrics power an in-app diagnostics screen and can be exported by the user for bug reports.

### ADR-011 Licence: MIT — Accepted (Greg, 2026-12-05)
*Consequences*: no code from the Termux app (GPL-3.0) may be copied into Vertex. Apache-2.0 code (including Termux's terminal libraries) may be used if its licence and NOTICE are kept, but ADR-007 already avoids it. Packages built from termux-packages are separate works distributed under their own licences in the package repository; they do not affect the app's licence. Every Gradle dependency must be MIT-compatible (Apache-2.0, BSD, MIT, OFL for fonts).

### ADR-012 Inline graphics deferred — Accepted (Phase 1 approval, 2026-12-05)
Sixel and Kitty graphics are post-v1. The cell model reserves a style flag for image placeholders so adding them does not change the scrollback format.

### ADR-013 Renderer on HWUI with per-row RenderNodes — Accepted (Phase 1 approval, 2026-12-05)
HWUI on Vulkan already caches glyphs on the GPU. Revisit with a custom Vulkan glyph-atlas renderer only if the 4K DeX budget (05 §9) is missed in Phase 13 benchmarks.

### ADR-014 Plugins as separate APKs with capability grants — Accepted (Phase 1 approval, 2026-12-05)
Real isolation requires a separate UID. In-process plugins (dynamic code loading) were rejected for security and because Android increasingly restricts dynamic code (07 §5).

### ADR-015 Settings in DataStore, structured data in Room — Accepted (Phase 1 approval, 2026-12-05)
Preferences are small, key-based and observed as flows: Proto DataStore. Sessions, profiles, repositories, plugins and the audit log are relational and queried: Room. dpkg owns installed-package state (06 §3).

### ADR-016 Termux compatibility by rebuilding, not by binary reuse — Accepted
Greg asked for Termux-compatible packages. Termux's binaries embed the `com.termux` prefix and its documentation says they cannot be used under another app package name. Vertex rebuilds the termux-packages recipes for its own prefix and keeps format, names, `pkg`/`apt`, environment variables and common `termux-*` command names compatible (06 §5).

### ADR-017 Branding — Accepted (Greg, 2026-12-05)
App name and display name **Vertex**; tagline **Terminal Without Limits**; default prompt **`vertex@android:~$`** (04 §5). Primary target as stated by Greg: Galaxy S24 Ultra, Android 14 baseline (minSdk 34), ARM64, Snapdragon 8 Gen 3. The test device itself runs Android 17, so behaviour is verified on 17 as well.

### ADR-018 One application ID for every build type — Accepted
Because the ID is compiled into every package (ADR-005), debug builds do not use an `applicationIdSuffix`. Debug and release cannot be installed side by side; a debug build replaces a release build only after uninstalling (different signing keys). This is the same constraint Termux has.

### ADR-019 Toolchain — Accepted (Phase 2 approval, 2026-12-05)
AGP 9.5 (built-in Kotlin, new DSL), Gradle 9.9 (AGP 9.5 needs at least 9.6), JDK 21 toolchain, KSP for Room and Hilt (no kapt, which built-in Kotlin does not support), NDK r28 (16 KB-aligned by default), CMake for `:engine:pty`. Versions are pinned in the version catalog in Phase 3 and updated deliberately.

### ADR-020 Room 2.8 for the database layer; Room 3 later — Proposed (Phase 3)
Room 3.0 is stable (3.0.3) but changes packages (`androidx.room3`), drops SupportSQLite and requires a `SQLiteDriver`. Phase 3 was written where the Google Maven repository was unreachable, so its APIs could not be checked against a compiler. Vertex uses Room 2.8 (maintenance releases continue) behind its own store interfaces, so moving to Room 3 later changes only `:data:database`'s internals. Revisit once builds run in the Vertex environment.

### ADR-021 Stores, not DAOs, are the database's public API — Accepted (Phase 3)
Entities and DAOs are `internal` to `:data:database`. Other modules use store interfaces (`ProfileStore`, `SessionStore`, …) that return immutable records and typed errors. This keeps Room out of every other module's classpath API and enforces invariants (one default profile, audit log cap, HTTPS-only repositories) in one place. Room generates Java sources (`room.generateKotlin=false`) so its generated code can implement `internal` classes.
