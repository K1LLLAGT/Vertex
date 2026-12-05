# Vertex — Phase 2: Project Structure

Status: **Draft for approval** (2026-12-05). Contains no implementation code. Phase 3 (Database Layer) starts after Greg approves this set.

Built on the approved Phase 1 architecture in `../architecture/` and Greg's decisions of 2026-12-05: application ID `com.vertex.terminal`, app and display name Vertex, tagline "Terminal Without Limits", prompt `vertex@android:~$`, MIT licence, repository https://github.com/K1LLLAGT/Vertex as source of truth.

| # | Document | Covers |
|---|----------|--------|
| 01 | [Project tree](01-project-tree.md) | Complete Android Studio project structure, standard module layout, module-specific folders |
| 02 | [Gradle layout](02-gradle-layout.md) | Toolchain, convention plugins, version catalog, per-module plugins and dependencies, layer enforcement, build types |
| 03 | [Package hierarchy](03-package-hierarchy.md) | Root package per module and the package tree inside each |
| 04 | [Module boundaries](04-module-boundaries.md) | Final dependency graph, what may cross each boundary, component ownership, Hilt and test boundaries |

## Changes to the Phase 1 architecture made here

1. `:ui:shell` is renamed `:ui:app-shell` so it does not share a leaf name with `:engine:shell`.
2. `:ui:theme` is a foundation module (with `:core`), because features and the terminal view draw UI; the architecture graph had them depending upward on it.
3. `:ui:app-shell` depends on the feature modules to place their screens in navigation.
4. `:benchmark` added (test-only) to measure the rendering budgets on the device.
5. New decisions ADR-017 (branding), ADR-018 (no debug application ID suffix) and ADR-019 (toolchain), in `../architecture/08-decision-records.md`.

## Still open

ADR-008 (package repository hosting) is needed before Phase 9, not now.
