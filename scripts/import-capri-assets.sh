#!/usr/bin/env bash
set -euo pipefail

# Lightweight asset importer for CapriCore Android (Step 1.1+).
# Copies ONLY the 2D Capri sprite sheets and sprite manifests from CapriCore v1.4.2,
# skipping 3D .meshbin files, LLM weights, ASR/TTS packs, and Python runtimes.

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
TARGET_DIR="$ROOT_DIR/assets/characters/capri"
RELEASE_URL="https://github.com/CapriChooms/CapriCore/releases/download/v1.4.0/capri-1.0.0.tar.gz"
RELEASE_SHA256="2ee59668a9788605c31fc05aac2fc50e4ecbc6539d40058efa66ca28fff97d70"

usage() {
  cat <<'EOF'
Usage:
  ./scripts/import-capri-assets.sh --source /path/to/CapriCore
  ./scripts/import-capri-assets.sh --download

Options:
  --source <dir>   Copy 2D Capri sprites from a local CapriCore v1.4.2 checkout or install
  --download       Download capri-1.0.0.tar.gz from GitHub Releases, verify SHA-256,
                   and extract only 2D sprite sheets into assets/characters/capri/
  -h, --help       Show this help text
EOF
}

copy_sprite_tree() {
  local src_base="$1"
  mkdir -p "$TARGET_DIR/sprites"

  if [[ -d "$src_base/v1" ]]; then
    rm -rf "$TARGET_DIR/sprites/v1"
    cp -R "$src_base/v1" "$TARGET_DIR/sprites/v1"
  fi
  if [[ -d "$src_base/poses-v2" ]]; then
    rm -rf "$TARGET_DIR/sprites/poses-v2"
    cp -R "$src_base/poses-v2" "$TARGET_DIR/sprites/poses-v2"
  fi

  local count
  count=$(find "$TARGET_DIR/sprites" -type f \( -name '*.png' -o -name '*.webp' \) | wc -l | tr -d ' ')
  echo "Imported $count 2D Capri sprite files into assets/characters/capri/sprites/."
}

if [[ $# -eq 0 ]]; then
  usage
  exit 1
fi

case "${1:-}" in
  --source)
    SRC_DIR="${2:-}"
    if [[ -z "$SRC_DIR" || ! -d "$SRC_DIR" ]]; then
      echo "Error: Provide a valid CapriCore directory after --source." >&2
      exit 1
    fi
    for candidate in \
      "$SRC_DIR/assets/capri/sprites" \
      "$SRC_DIR/data/characters/capri/sprites" \
      "$SRC_DIR/sprites" \
      "$SRC_DIR"; do
      if [[ -d "$candidate/v1" || -d "$candidate/poses-v2" ]]; then
        copy_sprite_tree "$candidate"
        exit 0
      fi
    done
    echo "Error: Could not find Capri 2D sprite folders (sprites/v1 or sprites/poses-v2) inside $SRC_DIR." >&2
    exit 1
    ;;
  --download)
    TMP_DIR="$(mktemp -d)"
    trap 'rm -rf "$TMP_DIR"' EXIT
    ARCHIVE="$TMP_DIR/capri-1.0.0.tar.gz"
    echo "Downloading capri-1.0.0.tar.gz..."
    curl -fsSL "$RELEASE_URL" -o "$ARCHIVE"
    ACTUAL_SHA="$(sha256sum "$ARCHIVE" | awk '{print $1}')"
    if [[ "$ACTUAL_SHA" != "$RELEASE_SHA256" ]]; then
      echo "Error: SHA-256 mismatch! Expected $RELEASE_SHA256, got $ACTUAL_SHA" >&2
      exit 1
    fi
    echo "SHA-256 verified. Extracting 2D sprite sheets..."
    tar -xzf "$ARCHIVE" -C "$TMP_DIR"
    FOUND_SPRITES="$(find "$TMP_DIR" -type d -name 'sprites' | head -n 1 || true)"
    if [[ -z "$FOUND_SPRITES" ]]; then
      echo "Error: Archive extracted without a sprites directory." >&2
      exit 1
    fi
    copy_sprite_tree "$FOUND_SPRITES"
    ;;
  -h|--help)
    usage
    ;;
  *)
    usage
    exit 1
    ;;
esac
