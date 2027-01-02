#!/usr/bin/env python3
"""Validate Android learning hub structure and Android Modern case-standardization index."""
from pathlib import Path
import re
import sys

ROOT = Path(__file__).resolve().parents[1]
ANDROID = ROOT / "learning/android-modern"
SLUGS = ["01-view-binding-fragment-lifecycle","02-viewmodel-savedstatehandle","03-coroutines-structured-concurrency","04-flow-stateflow-udf","05-retrofit-okhttp-repository","06-room-sql-migration","07-datastore-cache","08-navigation-deeplink-backstack","09-dependency-injection-hilt","10-paging3","11-workmanager","12-jetpack-compose","13-compose-state-effects-navigation","14-view-compose-interop","15-android-testing","16-r8-release-baseline-profiles","17-adaptive-large-screens","18-offline-first-catalog-app","19-kotlin-multiplatform","20-edge-to-edge-window-insets-predictive-back","21-credential-manager-passkeys","22-photo-picker-minimal-permissions","23-background-notification-platform-policy","24-compose-performance-adaptive"]
errors = []
required = ["README.md", "mkdocs.yml", "requirements-docs.txt", "docs/learning-roadmap.md", "docs/documentation-standard.md", "docs/technology-matrix.md", "learning/gradle/README.md", "learning/android-modern/README.md", "learning/android-modern/cases/README.md", ".github/workflows/docs-site.yml", "learning/android-modern/case-standard.md", "learning/android-modern/case-standardization-audit.md", "learning/android-modern/technical-deep-dive.md"]
for item in required:
    if not (ROOT / item).is_file():
        errors.append(f"Missing required file: {item}")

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
    if "内容状态：Guide" not in content:
        errors.append(f"Case {number:02d} missing maturity label")
    if f"./{slug}/README.md" not in index_text:
        errors.append(f"Case index missing {slug}")
    # Validate the required teaching content below instead of enforcing one
    # exact heading string; comprehensive cases may use a descriptive heading.
    if ("Minimum" not in content and "基础实现" not in content):
        errors.append(f"Case {number:02d} missing Minimum implementation")
    if ("Complete" not in content and "完整实现" not in content):
        errors.append(f"Case {number:02d} missing Complete implementation")
    if "Wrong" not in content or "Fixed" not in content:
        errors.append(f"Case {number:02d} missing Wrong → Fixed example")
    if "测试与实验" not in content:
        errors.append(f"Case {number:02d} missing test and experiment evidence")

audit_path = ANDROID / "case-standardization-audit.md"
if audit_path.is_file():
    audit_text = audit_path.read_text(encoding="utf-8")
    for number in range(1, len(SLUGS) + 1):
        if not re.search(rf"\|\s*{number:02d}\s+", audit_text):
            errors.append(f"Standardization audit missing Case {number:02d}")

sample_required = [
    "samples/android-modern/settings.gradle.kts",
    "samples/android-modern/build.gradle.kts",
    "samples/android-modern/app/build.gradle.kts",
    "samples/android-modern/app/src/main/AndroidManifest.xml",
    "samples/android-modern/app/src/main/java/com/example/androidmodernlab/MainActivity.kt",
    "samples/android-modern/app/src/main/java/com/example/androidmodernlab/case01/Case01Fragment.kt",
    "samples/android-modern/app/src/main/java/com/example/androidmodernlab/case02/QueryViewModel.kt",
    "samples/android-modern/app/src/main/java/com/example/androidmodernlab/case03/Case03ViewModel.kt",
    "samples/android-modern/app/src/main/java/com/example/androidmodernlab/case03/Case03ViewModelFactory.kt",
    "samples/android-modern/app/src/main/java/com/example/androidmodernlab/case04/ProductSearchViewModel.kt",
    "samples/android-modern/app/src/test/java/com/example/androidmodernlab/case02/QueryViewModelTest.kt",
    "samples/android-modern/app/src/test/java/com/example/androidmodernlab/case03/Case03ViewModelTest.kt",
    "samples/android-modern/app/src/test/java/com/example/androidmodernlab/case04/ProductSearchViewModelTest.kt",
    "samples/android-modern/app/src/main/java/com/example/androidmodernlab/case05/PostsApi.kt",
    "samples/android-modern/app/src/main/java/com/example/androidmodernlab/case06/CatalogDatabase.kt",
    "samples/android-modern/app/src/main/java/com/example/androidmodernlab/case07/SettingsRepository.kt",
    "samples/android-modern/app/src/main/res/navigation/case08_nav_graph.xml",
    "samples/android-modern/app/src/main/java/com/example/androidmodernlab/case09/NetworkModule.kt",
    "samples/android-modern/app/src/main/java/com/example/androidmodernlab/case10/DemoProductsPagingSource.kt",
    "samples/android-modern/app/src/main/java/com/example/androidmodernlab/case11/CatalogSyncWorker.kt",
    "samples/android-modern/app/src/main/java/com/example/androidmodernlab/case12/Case12Activity.kt",
    "samples/android-modern/app/src/androidTest/java/com/example/androidmodernlab/case12/Case12ComposeTest.kt",
    "samples/android-modern/app/src/main/java/com/example/androidmodernlab/case13/Case13Activity.kt",
    "samples/android-modern/app/src/main/java/com/example/androidmodernlab/case14/Case14Activity.kt",
    "samples/android-modern/app/src/main/java/com/example/androidmodernlab/case15/Case15ViewModel.kt",
    "samples/android-modern/app/proguard-rules.pro",
    "samples/android-modern/app/src/main/java/com/example/androidmodernlab/case17/Case17Activity.kt",
    "samples/android-modern/app/src/main/java/com/example/androidmodernlab/case18/OfflineCatalogRepository.kt",
    "samples/android-modern/shared-kmp/build.gradle.kts",
    "samples/android-modern/shared-kmp/src/commonMain/kotlin/com/example/androidmodernlab/shared/GreetingService.kt",
    "samples/android-modern/app/src/main/java/com/example/androidmodernlab/case20/Case20Activity.kt",
    "samples/android-modern/app/src/main/java/com/example/androidmodernlab/case21/Case21Activity.kt",
    "samples/android-modern/app/src/main/java/com/example/androidmodernlab/case22/Case22Activity.kt",
    "samples/android-modern/app/src/main/java/com/example/androidmodernlab/case18/Case18Database.kt",
    "samples/android-modern/app/src/main/java/com/example/androidmodernlab/case21/PasskeyRequestValidator.kt",
    "samples/android-modern/app/src/test/java/com/example/androidmodernlab/case21/PasskeyRequestValidatorTest.kt",
    "samples/android-modern/app/src/main/java/com/example/androidmodernlab/case22/PhotoSelectionValidator.kt",
    "samples/android-modern/app/src/test/java/com/example/androidmodernlab/case22/PhotoSelectionValidatorTest.kt",
    "samples/android-modern/app/src/test/java/com/example/androidmodernlab/case11/CatalogSyncWorkerTest.kt",
    "samples/android-modern/shared-kmp/src/commonTest/kotlin/com/example/androidmodernlab/shared/GreetingServiceTest.kt",
    "learning/android-modern/sample-lab.md",
    "learning/android-modern/compatibility-matrix.md",
    "learning/android-modern/implementation-roadmap.md",
    "learning/android-modern/practice-tracker.md",
]
for item in sample_required:
    if not (ROOT / item).is_file():
        errors.append(f"Missing Android Modern sample/guide file: {item}")


# Assert critical code paths, not only document headings.
critical_checks = {
    "samples/android-modern/app/src/main/java/com/example/androidmodernlab/case18/Case18Database.kt": ["android-modern-case18-offline.db"],
    "samples/android-modern/app/src/main/java/com/example/androidmodernlab/case18/OfflineCatalogRepository.kt": ["withTransaction", "deleteAll", "fetchSnapshot"],
    "samples/android-modern/app/src/main/java/com/example/androidmodernlab/case17/Case17Activity.kt": ["rememberSaveable", "selectedId"],
    "samples/android-modern/app/src/main/java/com/example/androidmodernlab/case21/PasskeyRequestValidator.kt": ["JsonParser.parseString", "challenge", "rpId"],
    "samples/android-modern/app/src/main/java/com/example/androidmodernlab/case22/PhotoSelectionValidator.kt": ['uri.scheme != "content"', "image/"],
    "samples/android-modern/app/src/main/java/com/example/androidmodernlab/case22/Case22Activity.kt": ["openInputStream", "Dispatchers.IO", "readStreamButton"],
    "samples/android-modern/app/src/main/java/com/example/androidmodernlab/case07/Case07Fragment.kt": ["resetButton"],
    "samples/android-modern/app/src/main/java/com/example/androidmodernlab/case11/CatalogSyncWorker.kt": ["Result.retry()", "Result.failure()"],
    "samples/android-modern/shared-kmp/build.gradle.kts": ["commonTest", "iosSimulatorArm64"],
    ".github/workflows/gradle-architecture-lab.yml": ["connectedDebugAndroidTest", "iosSimulatorArm64Test", "linkDebugFrameworkIosSimulatorArm64"],
}
for relative, markers in critical_checks.items():
    path = ROOT / relative
    if not path.is_file():
        errors.append(f"Missing critical implementation: {relative}")
        continue
    source = path.read_text(encoding="utf-8")
    for marker in markers:
        if marker not in source:
            errors.append(f"{relative} missing required implementation marker: {marker}")

if errors:
    print("\n".join("ERROR: " + error for error in errors))
    sys.exit(1)
print(f"Validated documentation hub, {len(SLUGS)} standalone cases, and standardized teaching workflow for all 24 cases.")
