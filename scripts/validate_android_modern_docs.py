#!/usr/bin/env python3
"""Validate Android learning hub structure and standalone case pages."""
from pathlib import Path
import sys
ROOT = Path(__file__).resolve().parents[1]
ANDROID = ROOT / "learning/android-modern"
SLUGS = ["01-view-binding-fragment-lifecycle","02-viewmodel-savedstatehandle","03-coroutines-structured-concurrency","04-flow-stateflow-udf","05-retrofit-okhttp-repository","06-room-sql-migration","07-datastore-cache","08-navigation-deeplink-backstack","09-dependency-injection-hilt","10-paging3","11-workmanager","12-jetpack-compose","13-compose-state-effects-navigation","14-view-compose-interop","15-android-testing","16-r8-release-baseline-profiles","17-adaptive-large-screens","18-offline-first-catalog-app","19-kotlin-multiplatform","20-edge-to-edge-window-insets-predictive-back","21-credential-manager-passkeys","22-photo-picker-minimal-permissions"]
errors = []
required = ["README.md", "mkdocs.yml", "requirements-docs.txt", "docs/learning-roadmap.md", "docs/documentation-standard.md", "docs/technology-matrix.md", "learning/gradle/README.md", "learning/android-modern/README.md", "learning/android-modern/cases/README.md", ".github/workflows/docs-site.yml"]
for item in required:
    if not (ROOT / item).is_file(): errors.append(f"Missing required file: {item}")
index = ANDROID / "cases/README.md"
index_text = index.read_text(encoding="utf-8") if index.exists() else ""
for number, slug in enumerate(SLUGS, 1):
    page = ANDROID / "cases" / slug / "README.md"
    if not page.is_file():
        errors.append(f"Missing standalone case {number:02d}: {slug}")
        continue
    content = page.read_text(encoding="utf-8")
    if f"案例 {number:02d}：" not in content and f"案例 {number}：" not in content:
        errors.append(f"Case title missing number {number:02d}")
    if "内容状态：Guide" not in content: errors.append(f"Case {number:02d} missing maturity label")
    if f"./{slug}/README.md" not in index_text: errors.append(f"Case index missing {slug}")
if errors:
    print("\\n".join("ERROR: " + e for e in errors)); sys.exit(1)
print(f"Validated documentation hub and {len(SLUGS)} standalone Android Modern cases.")
