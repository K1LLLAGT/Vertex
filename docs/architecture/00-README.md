# Vertex — Phase 1: System Architecture

Status: **Approved by Greg on 2026-12-05.** Application ID `com.vertex.terminal`, MIT licence. No implementation code is included. Phase 2 (Project Structure) is in `docs/project-structure/`.

## Documents

| # | Document | Covers |
|---|----------|--------|
| 00 | This file | Index, inputs, device profile, how hardware shaped the design |
| 01 | [High-level architecture](01-high-level-architecture.md) | Layers, processes, runtime topology, data flow |
| 02 | [Module architecture](02-module-architecture.md) | Every Gradle module, its responsibility, public surface, owner layer |
| 03 | [Dependency graph](03-dependency-graph.md) | Allowed module dependencies and the rules that enforce them |
| 04 | [PTY architecture](04-pty-architecture.md) | Pseudo-terminal, process spawning, exec model, lifecycle |
| 05 | [Terminal rendering architecture](05-terminal-rendering-architecture.md) | ANSI/VT parser, screen model, renderer, input, DeX |
| 06 | [Package manager architecture](06-package-manager-architecture.md) | Prefix, repositories, format, transactions, verification |
| 07 | [Security architecture](07-security-architecture.md) | Threat model, sandboxing, plugins, secrets, auditing |
| 08 | [Decision records](08-decision-records.md) | ADRs, including the open decisions that need Greg's call |

## Inputs read

All files in `/mnt/project-files/`: MASTER_PROMPT.md, instructions.txt, PROJECT_OVERVIEW.md, ARCHITECTURE_GOALS.md, MODULES.md, CODING_STANDARDS.md, DEVELOPMENT_RULES.md, DEVICE_CONTEXT.md, and the system profile (cpu.txt, memory.txt, kernel.txt, storage.txt, battery.json, deviceinfo.txt). wifi.json holds network identifiers only; it shaped nothing here and none of its values are reproduced.

Where documents disagree, this set follows **MASTER_PROMPT.md** (per Greg's instruction "Follow MASTER_PROMPT.md exactly"). It lists 15 phases; instructions.txt lists 12. The extra phases (Testing, CI/CD, Deployment) are treated as real phases.

## Device profile (measured, not assumed)

| Property | Docs say | Device dump shows | Design consequence |
|----------|----------|-------------------|--------------------|
| Model | Galaxy S24 Ultra | SM-S928U (US, Snapdragon, `ro.board.platform=pineapple`) | Qualcomm/Adreno paths only; no Exynos variant |
| OS | Android 14 | **Android 17, SDK 37, One UI 9** (`ro.build.version.sdk=37`, patch 2026-11-05). "android14" in the kernel string is only the GKI branch | Architecture targets Android 17 behaviour; minSdk stays 34 (device `first_api_level=34`). See ADR-002 |
| Kernel | — | Linux 6.1 GKI, aarch64, SMP PREEMPT | `/dev/ptmx` + devpts available to apps; seccomp + SELinux enforcing |
| ABI | arm64-v8a | `abilist=arm64-v8a`, **no 32-bit ABI** | Ship and build packages for aarch64 only; no armeabi fallback |
| CPU | Snapdragon 8 Gen 3 | 1× Cortex-X4 @3.40 GHz, 5× A720 @3.15 GHz, 2× A520 @2.27 GHz; ARMv9 features (asimd dot product, i8mm, bf16, sha3, crc32, atomics, **BTI, PAC**) | Hot threads are few and short; parser and renderer must not busy-spin. Native code built with `-mbranch-protection=standard` |
| Page size | — | 4 KB today, but `ro.product.cpu.pagesize.max=16384` | **All native code and all packages 16 KB-aligned** (also a Play requirement) |
| RAM | — | ~12 GB physical (10 Gi visible), ~4.5 Gi available, zram swap 6 Gi already 2.7 Gi used; `heapgrowthlimit=256m` | Scrollback stored off the Java heap in packed buffers; Android 17 memory limiter is a real kill risk (01 §5) |
| Storage | — | `/data` 461 G, 63 G free, FBE (`ro.crypto.type=file`) | Prefix lives in credential-encrypted storage; sessions cannot start before first unlock |
| GPU | — | Adreno, Vulkan, GLES 3.2, `ro.hwui.use_vulkan=true` | HWUI on Vulkan already accelerates Canvas; no custom GL renderer needed for v1 (05) |
| Display | AMOLED, high refresh | `lcd_density` 450 (FHD+ mode) / 600 native (QHD+), LTPO variable refresh, content-based refresh detection on | True-black theme, frame-rate voting (120 Hz while scrolling, low when idle) |
| Security | — | SELinux enforcing, locked bootloader, verified boot green, Knox, keystore `mdfpp` | No root assumptions anywhere; hardware-backed Keystore available |
| Processes | — | `settings_enable_monitor_phantom_procs=true` | Phantom-process killer is active; child-process budget is a first-class concern (04 §7) |
| Input | External keyboards, DeX | Bluetooth HID host enabled | Full hardware keyboard + mouse + touchpad path (05 §6) |
| Battery | Efficiency | Li-ion, health GOOD, charging at 32 °C | Idle cost ≈ 0: no polling, no wakelock unless user opts in |
