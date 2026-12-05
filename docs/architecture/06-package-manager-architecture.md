# 06 — Package Manager Architecture

## 1. Requirements driving the design

* **Termux-compatible packages** (Greg, 2026-12-05): same package names, same `.deb` format, same build recipes, same `pkg`/`apt` user experience, so Termux guides and scripts work in Vertex.
* **Sideload only**: no Play policy limits on downloading and executing code.
* Termux's own repositories **cannot** be used directly. Every Termux binary has `/data/data/com.termux/files/usr` compiled in, and the termux-packages documentation states that packages built for another app package name cannot use or be mixed with Termux's hosted packages. Compatibility therefore means *source and format* compatibility: Vertex rebuilds the termux-packages recipes for its own prefix and hosts its own repository.

## 2. Overview

```mermaid
flowchart TB
  subgraph Build["Build side (off-device, Phase 12/14)"]
    TP[termux-packages fork\nproperties.sh = Vertex app ID + prefix] --> CI[CI builders\naarch64, 16 KB aligned]
    CI --> SIGN[Repo signing\noffline key]
    SIGN --> REPO[(Vertex apt repository\nHTTPS mirrors)]
    CI --> BOOT[bootstrap-aarch64.zip]
  end
  subgraph Device["On device"]
    APK[Vertex APK\nembeds bootstrap] --> INST[BootstrapInstaller]
    INST --> PFX[$PREFIX\napt + dpkg + coreutils + shell]
    PFX -->|pkg / apt in a session| REPO
    UI[Package UI\n:feature:package-manager] --> PS[PackageService]
    PS -->|runs apt non-interactively\nin a hidden PTY| PFX
    PS --> CACHE[(Room: index cache,\nrepos, history)]
    WK[Update checker\nWorkManager] --> PS
  end
```

## 3. Source of truth

**dpkg's own database in `$PREFIX/var/lib/dpkg` is the single source of truth** for what is installed. Vertex does not keep a parallel installed-packages table, because users will also run `apt` and `dpkg` directly in the shell and two sources of truth would drift.

Room stores only what dpkg does not:

| Table | Content |
|-------|---------|
| `repositories` | Configured mirrors, enabled components, last fetch time, pinned signing-key fingerprint |
| `package_index_cache` | Parsed `Packages` index (name, version, description, size, section) for fast search and browsing in the UI. Rebuilt after every `apt update`; disposable |
| `package_transactions` | History of operations started from the UI or CLI bridge: what, when, result, log excerpt |

`02-module-architecture.md` §4 reflects this.

## 4. Package format and repository

| Aspect | Design |
|--------|--------|
| Format | Debian `.deb` (ar + control/data tarballs, xz or zstd), identical to Termux |
| Architecture | `aarch64` only (device has no 32-bit ABI). `all` for arch-independent packages |
| Repository layout | Standard apt layout: `dists/stable/main/binary-aarch64/Packages`, `InRelease` signed |
| Signing | Repository signed with a Vertex OpenPGP key kept offline (CI signing service, never on a developer machine). The public key ships in the bootstrap as a `vertex-keyring` package, so key rotation is a package update |
| Transport | HTTPS only; mirrors listed in `$PREFIX/etc/apt/sources.list.d/`. Android 17's default certificate transparency applies to the app's own HTTP; apt uses its own TLS stack from the prefix |
| Build | Fork of termux-packages with `scripts/properties.sh` changed to the Vertex application ID and prefix. The fork tracks upstream so recipe updates flow in; Vertex-specific packages live in a separate directory |
| Native alignment | All ELF objects linked with 16 KB maximum page size (`ro.product.cpu.pagesize.max=16384` on this device); CI rejects any package whose `LOAD` segments are not 16 KB aligned |
| Hardening | Built with branch protection (BTI/PAC, supported by the Cortex-X4/A720/A520 cores), `-fstack-protector-strong`, `_FORTIFY_SOURCE`, full RELRO |

**Scope of the repository** is a real cost: termux-packages has thousands of recipes. Proposed rollout (ADR-008): v1 hosts the bootstrap set plus the most-used developer packages (shells, editors, git, openssh, python, nodejs, clang, make, etc.); the rest is built on demand and added as CI capacity allows.

## 5. Termux compatibility layer

* Environment: `TERMUX_VERSION`, `TERMUX__PREFIX`, `TERMUX__HOME` and related variables are set (04 §5) to Vertex values, so scripts that inspect them behave.
* `pkg` is Termux's own wrapper, rebuilt; behaviour identical.
* `vertex-tools` package: Vertex's own command-line tools (`vertex-open`, `vertex-clipboard`, `vertex-setup-storage`, `vertex-reload-settings`, `vertex-wake-lock`) that talk to the app over the CLI bridge socket. It also provides `termux-open`, `termux-setup-storage`, `termux-clipboard-get/set`, `termux-wake-lock` and similar *command names* as aliases, so existing scripts run unmodified.
* Termux:API-style device access (camera, SMS, sensors) is not part of the package manager; it is a plugin concern (07 §5).
* Vertex never uses the `com.termux` application ID and never presents itself as Termux.

## 6. Bootstrap

| Step | Detail |
|------|--------|
| Packaging | `bootstrap-aarch64.zip` (built by termux-packages' bootstrap script against the Vertex prefix) embedded in the APK, with its SHA-256 recorded at build time |
| First run | Verify hash → extract into `files/usr-staging` → create symlinks from the bootstrap's symlink list → set permissions → `rename()` staging to `files/usr` atomically. A crash mid-way leaves no half-installed prefix |
| Free-space check | Requires bootstrap size × 3 free before starting (`/data` has 63 GB free today, but the check is unconditional) |
| Repair | If `$PREFIX` is missing or `dpkg --audit` reports breakage, the UI offers "Repair": reinstall bootstrap into staging, then reinstall the user's manually-installed package list (`apt-mark showmanual`) |
| Reset | "Reset environment" deletes `usr` (keeping `home` unless the user also chooses to remove it), then bootstraps again |

## 7. Operations from the UI

* The UI never edits dpkg state directly. `PackageService` runs `apt-get` with `-y`, `DEBIAN_FRONTEND=noninteractive` and `APT::Status-Fd` in a hidden PTY, parsing the status stream into progress events for the UI.
* **Locking**: if the user is running apt in a session, dpkg's lock is held; the UI shows "Package manager in use in session N" and waits, instead of failing.
* **Conffile prompts** default to keeping the user's file, logged in `package_transactions`.
* **Update checks**: a daily WorkManager job on an unmetered network runs `apt update` and diffs upgradable packages; it only notifies, never installs. Disabled entirely if the user turns it off.
* **Disk usage view**: per-package installed size from dpkg's status, plus cache size with a "Clean" action (`apt clean`).

## 8. Failure handling

| Failure | Handling |
|---------|----------|
| Signature invalid or key changed | apt refuses; UI shows the fingerprint mismatch and does not offer "ignore" |
| Network failure mid-download | apt retries per mirror; partial files resume |
| Interrupted dpkg (process killed by phantom-process limit or memory limiter) | Next operation detects `dpkg --audit` state and runs `dpkg --configure -a` before anything else |
| Disk full | Pre-check estimated size from the index; on failure, show space needed and offer `apt clean` |

## 9. Testability

* Bootstrap installer: instrumentation tests with a small signed test bootstrap; crash-injection between extract and rename.
* Status-fd parser and index parser: JVM unit tests on recorded apt output.
* Repository CI: every published package is checked for prefix correctness (no `com.termux` strings), 16 KB alignment, and installability in an emulator image.
