#!/usr/bin/env python3
"""Stage Markdown and linked source files for the MkDocs site without duplicating them in Git."""
from pathlib import Path
import shutil

ROOT = Path(__file__).resolve().parents[1]
DEST = ROOT / "docs-site/content"
SOURCES = (ROOT / "README.md", ROOT / "docs", ROOT / "learning/gradle", ROOT / "learning/android-modern")
SKIP_DIRS = {".git", ".gradle", "build", "__pycache__"}

if DEST.exists():
    shutil.rmtree(DEST)
DEST.mkdir(parents=True)

for source in SOURCES:
    if source.is_file():
        target = DEST / source.name
        target.parent.mkdir(parents=True, exist_ok=True)
        shutil.copy2(source, target)
        continue
    for path in source.rglob("*"):
        if any(part in SKIP_DIRS for part in path.parts):
            continue
        if path.is_dir():
            continue
        target = DEST / path.relative_to(ROOT)
        target.parent.mkdir(parents=True, exist_ok=True)
        shutil.copy2(path, target)

print(f"Prepared MkDocs source tree at {DEST.relative_to(ROOT)}")
