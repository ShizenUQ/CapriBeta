# Capri 2D Sprite Assets

This directory is kept intentionally lightweight in Git so the Android repository stays small.

The app ships with Capri's compact fallback silhouette (`res/drawable-nodpi/capri_fallback.png`), and automatically upgrades to the full 2D Capri sprite sheets when present under:

```text
assets/characters/capri/
└── sprites/
    ├── v1/
    │   ├── runtime-sprite-set.json
    │   ├── capri-neutral.png
    │   └── ...
    └── poses-v2/
        ├── runtime-poses.json
        └── ...
```

## Importing from CapriCore v1.4.2

From a local CapriCore checkout or installation:

```bash
./scripts/import-capri-assets.sh --source /path/to/CapriCore
```

Or download and SHA-256-verify the official `capri-1.0.0.tar.gz` pack directly:

```bash
./scripts/import-capri-assets.sh --download
```

Gradle automatically includes `assets/` via `android.sourceSets["main"].assets.srcDirs` in `app/build.gradle.kts`, while `.gitignore` excludes imported `.png`, `.webp`, and `.json` files from Git commits.
