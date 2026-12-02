"""Risk-based coverage floors: never count missing coverage as a pass."""
import csv
import sys

with open(sys.argv[1], encoding="utf-8", newline="") as stream:
    rows = list(csv.DictReader(stream))
if not rows:
    raise SystemExit("Missing JaCoCo data")

def check(name, subset, metric, floor):
    covered = sum(int(row[metric + "_COVERED"]) for row in subset)
    missed = sum(int(row[metric + "_MISSED"]) for row in subset)
    total = covered + missed
    percent = 100 * covered / total if total else 0
    print(f"{name} {metric}: {covered}/{total} = {percent:.2f}% (min {floor}%)")
    return bool(total and percent >= floor)

checks = [
    check("Global", rows, "LINE", 77),
    check("Global", rows, "BRANCH", 61.5),
    check("Controllers", [r for r in rows if r["PACKAGE"] == "com.proyecto.controller"], "LINE", 46),
    check("Security", [r for r in rows if r["PACKAGE"] == "com.proyecto.security"], "LINE", 95),
    check("IA privacy filter", [r for r in rows if r["CLASS"] == "FiltroDatosIaServiceImpl"], "LINE", 98),
    check("Import and utility", [r for r in rows if r["PACKAGE"] == "com.proyecto.util"], "LINE", 95),
]
sys.exit(0 if all(checks) else 1)
