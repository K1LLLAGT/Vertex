# 07 — Security Architecture

Covers `:platform:security`, the plugin trust model in `:feature:plugin-system`, and security rules every other module must follow.

## 1. Security stance, stated plainly

* Everything a user runs in a session runs **as the Vertex app UID** in Android's app sandbox. Android gives apps no user namespaces, no `unshare`, and no root, so Vertex **cannot** isolate one user command from another. This is the same model as Termux and it is stated in the app's security page.
* The sandbox boundary Vertex defends is therefore: **the Vertex UID versus everything else** (other apps, plugins, the network, terminal output from remote hosts, and anyone holding the phone).
* Real isolation exists only where Android provides a separate UID: **plugins are separate APKs** for this reason (§5).
* Device facts that shape this: SELinux enforcing, locked bootloader, verified boot green, hardware-backed Keystore (`mdfpp`), file-based encryption, Knox present. No design depends on root or Knox APIs.

## 2. Threat model

| # | Threat | Entry point | Primary controls |
|---|--------|-------------|------------------|
| T1 | Malicious or tampered package | Repository, mirror, network | Signed `InRelease`, pinned key, HTTPS, bootstrap hash (§4) |
| T2 | Malicious plugin | Plugin APK binding to Vertex | Per-plugin approval, capability grants, certificate pinning, audit (§5) |
| T3 | Hostile terminal output | `ssh` to a compromised host, `cat` of a crafted file | Escape-sequence hardening (§6) |
| T4 | Other apps abusing Vertex IPC | Exported components, sockets, intents | Minimal exports, permission-gated command execution, UID-checked bridge (§7) |
| T5 | Secrets at rest leaking | Device theft, backups, logs | Keystore-wrapped encryption, no cloud backup, log redaction (§8) |
| T6 | Shoulder surfing / screen capture | Recents thumbnail, screenshots, content capture | Automatic secure mode on password prompts (§9) |
| T7 | Tampered app update | Sideloaded APK replacement | Same-certificate updates, signed self-updater (§10) |
| T8 | Supply chain in the build | Gradle dependencies, CI | Dependency verification, pinned versions, offline signing keys (§11) |

## 3. Accepted risk: targetSdk 28

Sideload-only distribution lets Vertex target SDK 28 so packages execute directly (04 §1). The consequences, accepted as a trade-off:

* The app runs in the older `untrusted_app_27` SELinux domain, slightly more permissive than current domains (notably exec from app data, which is the point).
* Android may show users a "built for an older version of Android" notice and Play Protect may warn on install. The install guide documents this.
* Target-gated platform hardening introduced after API 28 does not apply automatically. Vertex adopts the relevant ones *voluntarily*: explicit `PendingIntent` mutability flags, explicit exported flags on every component, no implicit intents for internal communication, read-only native libraries, and `FLAG_SECURE` rather than content-capture toggles.

## 4. Package and bootstrap integrity (T1)

* apt verifies `InRelease` against the `vertex-keyring` package; the key fingerprint is also pinned in Room (`repositories`) and compared on each update, so a keyring swap is visible.
* Bootstrap zip SHA-256 is compiled into the APK and checked before extraction.
* Repository signing key is offline, used only by the CI signing step; a separate, revocable subkey per year.
* Adding a third-party repository requires explicit confirmation showing its key fingerprint, and is audited.

## 5. Plugin system security (T2)

**Model**: a plugin is a separate APK that declares a Vertex plugin manifest (metadata in its `AndroidManifest`) and binds Vertex's `PluginHostService` using contracts from `:sdk:plugin-api`. Vertex never loads plugin code into its own process (no `DexClassLoader`, no `System.load` of plugin libraries).

**Plugin kinds** (v1):
| Kind | Example | Runs where |
|------|---------|-----------|
| Device API provider | Camera, sensors, location, SMS (like Termux:API) | Plugin's own process and UID, with its own Android permissions |
| Command provider | Adds `vertex-<name>` commands that relay through the CLI bridge to the plugin | Plugin process |
| Data extensions | Colour schemes, extra-keys layouts, fonts | Data only, validated and parsed by Vertex; no code |

**Capabilities**: each plugin declares the capabilities it needs; the user grants each one on an approval screen. Proposed v1 set:
`session.create`, `session.write_input`, `session.read_output`, `files.home.read`, `files.home.write`, `notifications.post`, `commands.register`, `clipboard.read`, `clipboard.write`.
`session.read_output` and `session.write_input` are marked dangerous and require a second confirmation.

**Trust anchoring**:
* On approval, the plugin's signing certificate digest is pinned. If an update arrives with a different certificate, all grants are revoked and the user is asked again.
* Every binder call checks the calling UID → package → pinned certificate → granted capability, in that order, on every call (no caching across package changes; `PACKAGE_REPLACED`/`REMOVED` broadcasts invalidate).
* Calls are rate-limited per plugin and recorded in the audit log.
* Plugin API is versioned; Vertex refuses plugins built against a major version it does not support.

## 6. Hostile terminal output (T3)

| Sequence | Risk | Policy |
|----------|------|--------|
| OSC 52 clipboard write | Remote host silently replaces clipboard | Default "ask once per session"; configurable to allow/deny |
| OSC 52 clipboard read | Remote host reads clipboard | Disabled; not configurable in v1 |
| Title/icon report (CSI 21 t, 20 t) | Echo-back injection into the shell | Disabled (responds empty) |
| DECRQSS, other status reports | Echo-back injection | Responses limited to safe, fixed-format values |
| OSC 8 hyperlinks | Link text differs from target | Target URL shown before opening; only `http`, `https`, `file` (within home) and `ssh` schemes |
| Oversized OSC/DCS strings | Memory exhaustion | Capped at 64 KiB, then discarded |
| Control characters in titles | Notification/recents spoofing | Stripped before display outside the terminal |
| Multi-line paste | Accidental command execution | Bracketed paste when the app enabled it; otherwise confirm pastes containing newlines |

## 7. Inter-process surface (T4)

| Component | Exported | Protection |
|-----------|----------|------------|
| Launcher activity | Yes | Normal |
| Share / "open in Vertex" targets | Yes | Content is copied into `$HOME/downloads` or opened read-only; never executed |
| `RunCommandService` (external apps running commands, like Termux's RUN_COMMAND) | Yes | Custom permission with `dangerous` protection level, **and** a Vertex setting "Allow external apps" that is off by default, **and** per-caller approval. Every call audited |
| `PluginHostService` | Yes | §5 |
| `SessionService`, `PackageService` | No | Internal only |
| CLI bridge socket | n/a | Filesystem Unix socket under `$PREFIX/var/run` (app-private directory) plus `SO_PEERCRED` check that the peer UID is Vertex's own. Not an abstract socket, which other apps could reach |
| Content providers | Documents provider for `$HOME` (so the system Files app can browse it) | Grants only via the system picker; no blanket access |

## 8. Secrets and data at rest (T5)

* **Keys**: AES-256-GCM keys generated in Android Keystore, StrongBox-backed when the device reports it, non-exportable. Tink AEAD wraps data with them. `androidx.security:security-crypto` is deprecated and not used.
* **What is encrypted by Vertex** (beyond Android's file-based encryption): repository credentials, plugin grant records' integrity MACs, backup keys, the optional SSH key vault.
* **SSH key vault** (v1.x, designed now): private keys stored encrypted; unlocked with BiometricPrompt (Class 3 biometrics or device credential) into an in-app `ssh-agent` reachable through the agent socket for the session's lifetime.
* **Backups**: `android:allowBackup="false"` and data-extraction rules exclude everything, so the prefix and home never go to cloud backup or device transfer unencrypted. Vertex's own backup (`:feature:backup`) produces an archive encrypted with a key derived from a user passphrase (Argon2id), exported through the Storage Access Framework.
* **Logs**: `:data:logs` redacts anything tagged secret, command arguments, and paths under `$HOME`; terminal content is never logged.

## 9. Screen privacy (T6)

* Vertex reads the PTY's termios: when the foreground program turns `ECHO` off (password prompts in `sudo`-like tools, `ssh`, `gpg`), the window gets `FLAG_SECURE` and the IME is switched to no-personalised-learning for that input, then both are restored.
* A setting "Always hide terminal in recents and screenshots" applies `FLAG_SECURE` permanently.
* The IME is always opened with no personalised learning and no autocorrect for terminal input.

## 10. App update integrity (T7)

* APK signed with APK Signature Scheme v3 and a rotation-capable lineage; Android refuses updates signed with a different certificate.
* The self-updater (ADR-009) downloads over HTTPS, verifies a signed release manifest, checks the APK's signing certificate equals the installed app's before handing it to the package installer, and refuses downgrades.

## 11. Build and supply chain (T8)

* Gradle dependency verification (checksums and signatures) and a version catalog with pinned versions.
* Release signing keys and repository keys stored only in CI secrets / offline storage, never in the repository.
* R8 minification, `debuggable=false`, no cleartext traffic (network security config), and native code built with stack protector, FORTIFY, full RELRO and BTI/PAC branch protection.

## 12. Permission auditing

* **Android permissions requested**: `INTERNET`, `FOREGROUND_SERVICE`, `WAKE_LOCK`, `POST_NOTIFICATIONS`, `REQUEST_INSTALL_PACKAGES` (self-update only). Shared-storage access is requested only when the user runs `vertex-setup-storage`; the exact permission path for a targetSdk 28 app on Android 17 is verified on the device in Phase 8.
* **Audit log** (`audit_events`, append-only, 10 000 entries, oldest dropped): Android permission requests and results, plugin approvals and capability uses, external command executions, OSC 52 writes, repository and key changes, secure-mode switches. Viewable and exportable under Settings → Security.
* A **permission report** screen lists every grant Vertex holds and every plugin's capabilities, with one-tap revoke.

## 13. Device observations with no design action

* `cpu.txt` reports Spectre v2 "Vulnerable: Unprivileged eBPF enabled". Apps cannot call `bpf()` under Android's app seccomp policy, so this is not reachable from Vertex or its sessions.
* Knox is present; Vertex does not use Knox APIs, so it behaves identically on non-Samsung devices.
