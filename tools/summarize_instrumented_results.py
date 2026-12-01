"""Aggregate every instrumented-test XML into the GitHub step summary.

Exit 0 means "the suite produced results"; failures stay advisory because the
instrumented job is deliberately non-blocking. Exit 1 means "no results at all",
which is not a pass and must be visible as a failed step.
"""

import os
import sys
import xml.etree.ElementTree as ET
from pathlib import Path


def collect(root: Path):
    files = sorted(root.glob("**/TEST-*.xml"))
    totals = {"tests": 0, "failures": 0, "errors": 0, "skipped": 0}
    for path in files:
        attributes = ET.parse(path).getroot().attrib
        for field in totals:
            totals[field] += int(attributes.get(field, 0) or 0)
    return files, totals


def lines(files, totals) -> list[str]:
    suites = len(files)
    if suites == 0:
        return [
            "### Instrumented tests: DID NOT RUN",
            "",
            "No TEST-*.xml results were produced. The emulator may have failed to boot "
            "or the job may have been cancelled. This is not a pass.",
        ]
    header = (
        "### Instrumented tests: "
        + ("FAILED (advisory)" if totals["failures"] or totals["errors"] else "PASSED")
    )
    body = (
        f"{totals['tests']} tests across {suites} suites: "
        f"{totals['failures']} failed, {totals['errors']} errored, "
        f"{totals['skipped']} skipped."
    )
    if totals["failures"] or totals["errors"]:
        body += " The run is advisory: the APK still builds and publishes."
    else:
        body += " All instrumented tests passed."
    return [header, "", body]


def main() -> int:
    root = Path(sys.argv[1] if len(sys.argv) > 1 else "app/build/outputs/androidTest-results")
    files, totals = collect(root)
    report = lines(files, totals)
    text = "\n".join(report) + "\n"
    sys.stdout.write(text)
    summary = os.environ.get("GITHUB_STEP_SUMMARY")
    if summary:
        with open(summary, "a", encoding="utf-8") as handle:
            handle.write(text)
    return 0 if files else 1


if __name__ == "__main__":
    raise SystemExit(main())
