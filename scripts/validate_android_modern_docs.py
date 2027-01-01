#!/usr/bin/env python3
from pathlib import Path
import sys

root = Path(__file__).resolve().parents[1]
base = root / "learning/android-modern"
required = [
    "README.md", "architecture-roadmap.md", "study-guide.md",
    "architecture-decisions.md", "migration-playbook.md",
    "cases/README.md", "cases/casebook.md", "lab/README.md"
]
errors = [f"Missing {p}" for p in required if not (base / p).is_file()]
casebook = (base / "cases/casebook.md").read_text(encoding="utf-8") if (base / "cases/casebook.md").exists() else ""
for i in range(1, 20):
    marker = f"案例 {i:02d}："
    if marker not in casebook:
        errors.append(f"Casebook missing {marker}")
for heading in ("要解决的问题", "核心知识", "关键代码", "实操步骤", "练习任务", "验收标准"):
    if heading not in casebook:
        errors.append(f"Casebook missing section: {heading}")
if errors:
    print("\n".join("ERROR: " + e for e in errors))
    sys.exit(1)
print("Validated Android modern curriculum: 19 cases and required guide documents.")
