"""Require zero SpotBugs findings, including low priority, without exclusions."""
import sys
import xml.etree.ElementTree as ET

root = ET.parse(sys.argv[1]).getroot()
summary = root.find("FindBugsSummary")
errors = root.find("Errors")
if summary is None or int(summary.get("total_classes", "0")) <= 0:
    raise SystemExit("Missing analyzed classes")
if errors is None or errors.get("errors") != "0" or errors.get("missingClasses") != "0":
    raise SystemExit("Incomplete analysis")
findings = root.findall("BugInstance")
for bug in findings:
    print(bug.get("type"), bug.find("Class").get("classname"))
print("classes:", summary.get("total_classes"), "findings:", len(findings))
sys.exit(1 if findings or summary.get("total_bugs") != "0" else 0)
