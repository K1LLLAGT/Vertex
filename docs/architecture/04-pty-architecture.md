# 04 — PTY Architecture

Covers `:engine:pty`, `:engine:shell`, and the session lifecycle in `:platform:services`.

## 1. Decisions this design rests on

* **Distribution is sideload only** (Greg, 2026-12-05). Vertex is not bound by Play's target-API rule, so it uses **targetSdk 28** with compileSdk 37 (ADR-002).
* With targetSdk 28 the app runs in the `untrusted_app_27` SELinux domain, which may `execve()` files in its own data directory. This is what lets packages installed at runtime run directly, exactly as in Termux's F-Droid/GitHub builds.
* Android 17 still installs apps targeting 24 or above (`INSTALL_FAILED_DEPRECATED_SDK_VERSION` below that), so 28 has headroom. The risk that a future Android raises the floor or removes the `_27` domain is tracked in ADR-003 with a prepared fallback (§4.3).

## 2. Components

```mermaid
flowchart LR
  subgraph Kotlin
    SM[SessionManager\n:platform:services] --> SL[ShellLauncher\n:engine:shell]
    SL --> PS[PtySpawner API\n:engine:pty]
    SM --> SES[Session]
    SES --> RD[Reader thread]
    SES --> WR[Writer coroutine]
    SES --> EMU[Emulator\n:engine:terminal]
    REAP[ProcessReaper\n1 thread, all sessions]
  end
  subgraph Native["libvertex-pty.so (C, NDK)"]
    SPAWN[spawn: ptmx + fork + exec]
    WIN[set window size]
    SIG[signal process group]
    PIDFD[pidfd open/poll/wait]
  end
  PS --> SPAWN & WIN & SIG
  REAP --> PIDFD
```

The native layer is deliberately small (four operations). All policy (what to run, with which environment) is Kotlin.

## 3. Spawn sequence

Performed in native code, with everything the child needs prepared *before* `fork()` so the child only makes async-signal-safe calls (the JVM is multithreaded):

1. Kotlin builds the launch spec: absolute executable path, argv, envp, cwd, rows/cols, pixel size.
2. Native: `posix_openpt(O_RDWR | O_NOCTTY | O_CLOEXEC)`, `grantpt`, `unlockpt`, `ptsname_r`; set initial `termios` (UTF-8 input flag `IUTF8`, sane `VERASE`), set `TIOCSWINSZ`.
3. `fork()`. In the child: reset signal mask and dispositions, `setsid()`, open the slave, `ioctl(TIOCSCTTY)`, `dup2` to 0/1/2, close every other fd with `close_range(3, ~0U, 0)` (kernel 6.1 supports it), `chdir`, `execve`. On failure write errno to a CLOEXEC status pipe and `_exit(127)`.
4. Parent reads the status pipe: EOF means exec succeeded; otherwise it returns a typed spawn error (not found, permission, exec format).
5. Parent opens a `pidfd` for the child (`pidfd_open`, kernel ≥ 5.3, device has 6.1) and hands master fd + pidfd to Kotlin wrapped as `ParcelFileDescriptor`s so ownership and closing are explicit.

## 4. Execution model and the prefix

### 4.1 Layout (Termux-compatible)

Packages are Termux-compatible (Greg, 2026-12-05), so Vertex reproduces Termux's layout under its own application ID:

| Path | Purpose |
|------|---------|
| `/data/data/com.vertex.terminal/files/usr` | `$PREFIX` (bin, lib, etc, share, var, tmp) |
| `/data/data/com.vertex.terminal/files/home` | `$HOME` |
| `/data/data/com.vertex.terminal/files/usr-staging` | Bootstrap and transactional install staging (06) |

The application ID `com.vertex.terminal` is final: it is compiled into every package binary (ADR-005). For the same reason debug builds use the same ID, with no suffix (ADR-018).

### 4.2 How a command runs

* Shells and packages execute directly from `$PREFIX/bin` (allowed by targetSdk 28).
* `LD_LIBRARY_PATH` is not needed: packages are built with `RUNPATH` pointing into `$PREFIX/lib`, as Termux does.
* Scripts with `#!/bin/sh` or `#!/usr/bin/env` shebangs are common. Vertex ships an `LD_PRELOAD` exec shim (the role `termux-exec` plays) that rewrites such interpreter paths to `$PREFIX/bin/...`. It is a Vertex-built package so its behaviour is compatible with Termux recipes that expect it.

### 4.3 Fallback if direct exec is ever blocked (not built in v1)

If a future Android stops honouring targetSdk 28 for exec, the shim switches to routing every `execve` through `/system/bin/linker64 <binary>`, and the bootstrap's core tools move into the APK's native library directory. This is the method Termux uses for its Play Store build. It is documented here so the change is a configuration of the shim, not a redesign.

## 5. Environment for a session

Built by `:engine:shell` from the profile (Room) plus defaults:

`PREFIX`, `HOME`, `TMPDIR=$PREFIX/tmp`, `PATH=$PREFIX/bin`, `LANG=en_US.UTF-8`, `TERM=xterm-256color`, `COLORTERM=truecolor`, `SHELL`, `LD_PRELOAD=$PREFIX/lib/libvertex-exec.so`, plus the default prompt `PS1='vertex@android:\w\$ '` (shipped in the bootstrap's shell profile, so `~` renders as `vertex@android:~$`), plus `TERMUX_VERSION` and the `TERMUX__*` variables that Termux packages read, set to Vertex's values, for package compatibility.

The Android environment variables Vertex inherits (`ANDROID_DATA`, `ANDROID_ROOT`, `BOOTCLASSPATH`, etc.) are passed through because some tools (`am`, `pm`) need them. Nothing else from the app process leaks in: the env is built from an allowlist, never copied wholesale.

## 6. I/O, threading and back-pressure

| Concern | Design | Device reason |
|---------|--------|---------------|
| Read | One blocking reader thread per session, 64 KiB buffer, hands chunks to the emulator's single-thread dispatcher | Blocking read costs nothing when idle (battery); 64 KiB lets a `cat` of a large file amortise wakeups |
| Write | Writer coroutine on the IO dispatcher draining a bounded channel; paste is chunked to 4 KiB with bracketed-paste markers when the app enabled them | Prevents a large paste from blocking the UI thread |
| Back-pressure | If the emulator falls behind by > 4 MiB of unparsed bytes, the reader stops reading; the kernel PTY buffer fills and the producer blocks. The screen shows the latest state on the next frame rather than every intermediate frame | Keeps `yes` or `cat /dev/urandom` from exhausting memory under the Android 17 memory limiter |
| Exit detection | One `ProcessReaper` thread `poll()`s all sessions' pidfds and calls `waitid(P_PIDFD)` when one is readable | One thread for all sessions instead of one blocked `waitpid` thread each |
| Resize | Debounced to one `TIOCSWINSZ` per frame while a DeX window is dragged; kernel then sends `SIGWINCH` to the foreground group | DeX resizing produces dozens of size changes per second |
| Signals | Ctrl-C etc. are bytes through the line discipline. The UI "kill" action sends `SIGHUP` then `SIGKILL` after 3 s to the session's process group | |

## 7. Session lifecycle and Android process limits

```mermaid
stateDiagram-v2
  [*] --> Starting: open session
  Starting --> Running: exec ok
  Starting --> Failed: spawn error
  Running --> Exited: shell exits (status kept)
  Running --> Killed: user kill / process death
  Exited --> [*]: user closes or auto-close setting
  Failed --> [*]
  Killed --> [*]
```

* `SessionService` is started as a foreground service with the first session and stopped after the last exits. Its notification lists sessions and offers "Exit all" and the optional wakelock toggle.
* **Phantom-process limit**: Android kills app child processes beyond 32 in total and can kill CPU-heavy ones in the background; this device has the monitor enabled. Vertex counts live descendants by walking `/proc` for its own UID once per 5 s *only while sessions exist*, warns at 24, and links the user to Developer options → "Disable child process restrictions" (available on Android 14 and later). Killed processes are reported in the session instead of silently disappearing.
* **Process death**: sessions are not restorable (their processes die with the app). Session descriptions (profile, cwd, title) are restored so the user can reopen them in one tap. `ApplicationExitInfo` is read on next start and the reason (memory limiter, user swipe, crash) is shown.
* **Direct boot**: the prefix lives in credential-encrypted storage, so no session can start before first unlock. The service is not direct-boot aware.

## 8. Failure modes handled explicitly

| Failure | Handling |
|---------|----------|
| Bootstrap missing or corrupt | Session start is blocked; the UI offers repair (06 §6) |
| Shell binary missing | Fall back to `/system/bin/sh` with a banner explaining why |
| `/dev/ptmx` open fails | Typed error with errno; no retry loop |
| EIO on read after the slave closes | Normal end of output; wait for the reaper's exit status |
| Out of memory risk | Back-pressure (§6) and scrollback caps (05 §3) |

## 9. Testability

* Native layer: instrumentation tests on device spawning `/system/bin/sh -c` with known output, resize and signal behaviour, and exit codes.
* Kotlin layer: `PtySpawner` is an interface; session logic is tested against a real PTY on device and against in-memory byte streams on the JVM (real objects, not mocks, per DEVELOPMENT_RULES.md).
