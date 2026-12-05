# Vertex Architecture Decisions

## Decision Log

Major architectural decisions are recorded here.

Full records with context and consequences: [docs/architecture/08-decision-records.md](docs/architecture/08-decision-records.md).

### Status

| ADR | Decision | Status |
|-----|----------|--------|
| 001 | Follow MASTER_PROMPT.md's 15 phases | Accepted |
| 002 | minSdk 34, targetSdk 28, compileSdk 37 (sideload only) | Accepted |
| 003 | Packages execute directly from the prefix; linker64 fallback prepared | Accepted |
| 004 | Hilt for dependency injection | Accepted |
| 005 | Application ID `com.vertex.terminal` | Accepted |
| 006 | Single app process for v1 | Accepted |
| 007 | Own terminal emulator core | Accepted |
| 008 | Package repository hosting | Open (before Phase 9) |
| 009 | Signed self-updater | Accepted |
| 010 | Local-only, opt-in analytics | Accepted |
| 011 | MIT licence | Accepted |
| 012 | Inline graphics deferred | Accepted |
| 013 | Renderer on HWUI with per-row RenderNodes | Accepted |
| 014 | Plugins as separate APKs with capability grants | Accepted |
| 015 | DataStore for settings, Room for structured data | Accepted |
| 016 | Termux compatibility by rebuilding packages | Accepted |
| 017 | Branding: Vertex, "Terminal Without Limits", `vertex@android:~$` | Accepted |
| 018 | One application ID for every build type | Accepted |
| 019 | Toolchain: AGP 9.5, Gradle 9.9, JDK 21, KSP, NDK r28 | Accepted (Phase 2 approval) |
| 020 | Room 2.8 now, Room 3 later behind store interfaces | Proposed (Phase 3) |
| 021 | Store interfaces are the database's public API | Accepted (Phase 3) |
