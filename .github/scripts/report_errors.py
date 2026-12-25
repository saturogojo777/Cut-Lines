"""CI error reporter: surfaces Gradle compiler/lint/test errors as annotations.

Reads gradle-build.log + lint/JUnit XML reports, emits ::error:: workflow
commands (annotations) and a step-summary section. Exits 1 when Gradle failed
or any error was parsed, else 0. Run from the repo root.
"""
import glob
import os
import re
import sys
import traceback
import xml.etree.ElementTree as ET

print('::error::reporter-started', flush=True)

def esc(value):
    return str(value).replace("%", "%25").replace("\r", "%0D").replace("\n", "%0A")

def rel(path):
    if not path:
        return ""
    path = path.strip()
    if "/Cut-Lines/" in path:
        return path.rsplit("/Cut-Lines/", 1)[1]
    return path

def emit(level, file, line, col, title, msg):
    props = []
    if file:
        props.append("file=" + rel(file))
    if line:
        props.append("line=" + str(line))
    if col:
        props.append("col=" + str(col))
    if title:
        props.append("title=" + esc(title))
    if props:
        print("::" + level + " " + ",".join(props) + ":" + esc(msg), flush=True)
    else:
        print("::" + level + "::" + esc(msg), flush=True)

errors = []

# 1) Kotlin/Java compiler errors from the Gradle log.
log_text = ""
if os.path.exists("gradle-build.log"):
    with open("gradle-build.log", errors="replace") as fh:
        log_text = fh.read()
for m in re.finditer(r"^e:\s+file://(\S+?):(\d+):(\d+)[:\s]+(.*)$", log_text, re.M):
    errors.append((m.group(1), m.group(2), m.group(3), "Kotlin compile", m.group(4)))
for m in re.finditer(r"^(/.*?\.java):(\d+):(?:\d+:)?\s*error:\s*(.*)$", log_text, re.M):
    errors.append((m.group(1), m.group(2), "", "Java compile", m.group(3)))

# 2) Android lint errors (structured XML report).
for xml_path in glob.glob("app/build/reports/lint-results-*.xml"):
    try:
        root = ET.parse(xml_path).getroot()
    except Exception:
        continue
    for issue in root.iter("issue"):
        if issue.get("severity") not in ("Error", "Fatal"):
            continue
        locs = issue.findall("location")
        if not locs:
            locs = [None]
        for loc in locs:
            errors.append((
                ((loc.get("file") if loc is not None else issue.get("file")) or ""),
                ((loc.get("line") if loc is not None else "") or ""),
                ((loc.get("column") if loc is not None else "") or ""),
                "Lint " + (issue.get("id") or ""),
                issue.get("message") or "",
            ))

# 3) JUnit test failures/errors (app + core modules).
for xml_path in glob.glob("**/build/test-results/**/TEST-*.xml", recursive=True):
    try:
        root = ET.parse(xml_path).getroot()
    except Exception:
        continue
    for testcase in root.iter("testcase"):
        for failure in list(testcase):
            if failure.tag not in ("failure", "error"):
                continue
            text = failure.text or ""
            m1 = re.search(r"(/[\w.\-/]+?\.(?:kt|java)):(\d+)", text)
            if m1:
                tfile, tline = m1.group(1), m1.group(2)
            else:
                tfile, tline = "", ""
                short = re.search(r"\(([\w]+\.(?:kt|java)):(\d+)\)", text)
                if short:
                    found = glob.glob("**/" + short.group(1), recursive=True)
                    if found:
                        tfile, tline = found[0], short.group(2)
            msg = failure.get("message") or (text.splitlines() or [""])[0]
            errors.append((
                tfile,
                tline,
                "",
                (testcase.get("classname") or "") + "." + (testcase.get("name") or ""),
                msg,
            ))

for file, line, col, title, msg in errors:
    emit("error", file, line, col, title, msg)

summary_path = os.environ.get("GITHUB_STEP_SUMMARY", "")
lines = []
if errors:
    lines.append("### Gradle errors: " + str(len(errors)) + " (all surfaced in one run)")
    for file, line, col, title, msg in errors:
        loc = rel(file) + ((":" + str(line)) if line else "")
        lines.append("- `" + loc + "` **" + title + "** " + str(msg).replace("\n", " "))
else:
    lines.append("### No compiler/lint/test errors parsed")
if summary_path:
    with open(summary_path, "a") as fh:
        fh.write("\n".join(lines) + "\n")

gradle_failed = os.environ.get("GRADLE_EXIT", "0") not in ("", "0")
if gradle_failed or errors:
    emit("error", "", "", "", "Gradle diagnostics",
         "gradle_exit=" + str(os.environ.get("GRADLE_EXIT")) +
         " parsed_errors=" + str(len(errors)))
if gradle_failed:
    # Always surface the raw tail: failures that match no parser
    # (manifest merger, lint crash, daemon OOM, ...) must still be
    # diagnosable from annotations alone.
    for tline in log_text.splitlines()[-40:]:
        stripped = tline.strip()
        if stripped:
            emit("error", "", "", "", "Gradle tail", stripped[:300])
sys.exit(1 if (gradle_failed or errors) else 0)