#!/usr/bin/env python3
from pathlib import Path
import sys
root = Path(__file__).resolve().parents[1]
base = root / "learning/android-modern"
required = ["README.md", "architecture-roadmap.md", "study-guide.md", "architecture-decisions.md", "migration-playbook.md", "cases/README.md", "cases/casebook.md", "cases/case-walkthroughs.md", "lab/README.md"]
errors = [f"Missing {p}" for p in required if not (base / p).is_file()]
walk = (base / "cases/case-walkthroughs.md").read_text(encoding="utf-8") if (base / "cases/case-walkthroughs.md").exists() else ""
for i in range(1, 20):
    if f"案例 {i:02d}：" not in walk: errors.append(f"Walkthrough missing case {i:02d}")
for h in ("要解决的问题", "核心心智模型", "分步实施", "核心代码", "独立练习", "运行与测试验证", "常见错误", "验收清单", "小测验"):
    if h not in walk: errors.append(f"Walkthrough missing section: {h}")
book = (base / "cases/casebook.md").read_text(encoding="utf-8") if (base / "cases/casebook.md").exists() else ""
for i in range(1, 20):
    if f"案例 {i:02d}：" not in book: errors.append(f"Casebook missing case {i:02d}")
if errors:
    print("\n".join("ERROR: " + e for e in errors)); sys.exit(1)
print("Validated Android modern curriculum: 19 overview cases and 19 step-by-step lessons.")
