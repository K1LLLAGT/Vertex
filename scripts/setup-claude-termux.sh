#!/data/data/com.termux/files/usr/bin/bash
# Fix Claude Code native binary on Termux (Android ARM64).
#
# Problem: Anthropic doesn't ship a linux-arm64-android native binary.
# The linux-arm64 build requires glibc, which Android/Termux lacks.
# Solution: run the linux-arm64 binary inside the Ubuntu proot-distro
# container (which has glibc), and replace claude.exe with a thin wrapper.
#
# Prerequisites:
#   pkg install proot-distro
#   proot-distro install ubuntu

set -euo pipefail

CLAUDE_BIN_DIR="$(npm root -g)/@anthropic-ai/claude-code/bin"
CLAUDE_EXE="$CLAUDE_BIN_DIR/claude.exe"
UBUNTU_ROOT="/data/data/com.termux/files/usr/var/lib/proot-distro/containers/ubuntu/rootfs"
UBUNTU_CLAUDE="/usr/local/bin/claude"
VERSION="$(npm list -g @anthropic-ai/claude-code --depth=0 2>/dev/null | grep claude-code | sed 's/.*@//')"

echo "==> Claude Code version: ${VERSION:-unknown}"

# 1. Verify prerequisites
if ! command -v proot-distro &>/dev/null; then
  echo "ERROR: proot-distro not installed. Run: pkg install proot-distro"
  exit 1
fi

if [ ! -d "$UBUNTU_ROOT" ]; then
  echo "ERROR: Ubuntu container not found. Run: proot-distro install ubuntu"
  exit 1
fi

if [ ! -f "$UBUNTU_ROOT/lib/aarch64-linux-gnu/libc.so.6" ]; then
  echo "ERROR: Ubuntu container is missing glibc. Try: proot-distro login ubuntu -- apt-get install -y libc6"
  exit 1
fi

# 2. Download and extract the linux-arm64 binary
echo "==> Downloading @anthropic-ai/claude-code-linux-arm64@${VERSION}..."
TMPDIR_PKG="$(mktemp -d -p "$HOME")"
trap 'rm -rf "$TMPDIR_PKG"' EXIT

(cd "$TMPDIR_PKG" && npm pack "@anthropic-ai/claude-code-linux-arm64@${VERSION}" --quiet)
tar -xzf "$TMPDIR_PKG"/anthropic-ai-claude-code-linux-arm64-*.tgz -C "$TMPDIR_PKG" package/claude

# 3. Install binary into Ubuntu rootfs
echo "==> Installing binary into Ubuntu rootfs at $UBUNTU_CLAUDE..."
python3 - <<EOF
import shutil, os
shutil.copy2("$TMPDIR_PKG/package/claude", "$UBUNTU_ROOT$UBUNTU_CLAUDE")
os.chmod("$UBUNTU_ROOT$UBUNTU_CLAUDE", 0o755)
EOF

# 4. Replace claude.exe stub with proot wrapper
echo "==> Installing proot wrapper at $CLAUDE_EXE..."
python3 - <<EOF
import os
dst = "$CLAUDE_EXE"
try:
    os.remove(dst)
except FileNotFoundError:
    pass
with open(dst, "w") as f:
    f.write(
        "#!/data/data/com.termux/files/usr/bin/bash\n"
        'exec proot-distro login ubuntu -- $UBUNTU_CLAUDE "$@"\n'
    )
os.chmod(dst, 0o755)
EOF

# 5. Verify
echo "==> Testing..."
if claude --version; then
  echo "==> Done. Claude Code is working via proot-distro Ubuntu."
else
  echo "ERROR: claude --version failed after setup."
  exit 1
fi
