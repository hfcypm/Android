#!/usr/bin/env python3
from pathlib import Path
import sys

root = Path(__file__).resolve().parents[1]
base = root / "learning/android-modern"
required = [
    "README.md",
    "architecture-roadmap.md",
    "study-guide.md",
    "architecture-decisions.md",
    "migration-playbook.md",
    "cases/README.md",
    "cases/casebook.md",
    "cases/case-walkthroughs.md",
    "cases/advanced-cases.md",
    "lab/README.md",
]
errors = [f"Missing {path}" for path in required if not (base / path).is_file()]

walk = (base / "cases/case-walkthroughs.md").read_text(encoding="utf-8") if (base / "cases/case-walkthroughs.md").exists() else ""
for number in range(1, 20):
    marker = f"案例 {number:02d}："
    if marker not in walk:
        errors.append(f"Walkthrough missing {marker}")

for heading in ("要解决的问题", "核心心智模型", "分步实施", "核心代码", "独立练习", "运行与测试验证", "常见错误", "验收清单", "小测验"):
    if heading not in walk:
        errors.append(f"Walkthrough missing section: {heading}")

book = (base / "cases/casebook.md").read_text(encoding="utf-8") if (base / "cases/casebook.md").exists() else ""
for number in range(1, 20):
    if f"案例 {number:02d}：" not in book:
        errors.append(f"Casebook missing case {number:02d}")

advanced_path = base / "cases/advanced-cases.md"
advanced = advanced_path.read_text(encoding="utf-8") if advanced_path.exists() else ""
for number, title in (
    (20, "Edge-to-edge、WindowInsets 与 Predictive Back"),
    (21, "Credential Manager 与 Passkeys"),
    (22, "Photo Picker 与最小权限设计"),
):
    if f"案例 {number}：" not in advanced or title not in advanced:
        errors.append(f"Advanced cases missing case {number}: {title}")

for path, label in (
    (base / "README.md", "22 个案例目录"),
    (base / "cases/README.md", "Android 现代化进阶案例"),
):
    if path.exists() and label not in path.read_text(encoding="utf-8"):
        errors.append(f"Index {path.relative_to(root)} missing label: {label}")

if errors:
    print("\n".join("ERROR: " + error for error in errors))
    sys.exit(1)

print("Validated Android modern curriculum: 19 core walkthroughs, 19 case summaries, and 3 advanced cases (22 total).")
