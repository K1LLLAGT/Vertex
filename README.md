# Vertex

Terminal Without Limits

Vertex is a next-generation Android terminal platform inspired by Termux and optimized for modern Android devices.

Target:
- Samsung Galaxy S24 Ultra
- Android 14
- ARM64

Status:
Architecture and planning phase.

## Setup

### Claude Code on Termux

Anthropic doesn't ship an Android-native binary, and the standard `linux-arm64` build requires glibc which Termux lacks. Use the provided setup script to install Claude Code via the Ubuntu proot-distro container.

**Prerequisites:**

```sh
pkg install proot-distro
proot-distro install ubuntu
```

**Install:**

```sh
bash scripts/setup-claude-termux.sh
```

The script downloads the `linux-arm64` binary, installs it into the Ubuntu container (which provides glibc), and replaces the broken stub with a thin wrapper. Subsequent `claude` invocations run through proot with ~1–2s startup overhead.

**Re-run after `npm update -g @anthropic-ai/claude-code`** to keep the binary in sync with the wrapper package.
