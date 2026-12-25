"""CI error reporter: surfaces Gradle compiler/lint/test errors as annotations.

Reads gradle-build.log + lint/JUnit XML reports, emits ::error:: workflow
commands (annotations) and a step-summary section. Exits 1 when Gradle failed
or any error was parsed, else 0. Run from the repo root:
    python3 .github/scripts/report_errors.py
Env: GRADLE_EXIT (Gradle step exit code), GITHUB_STEP_SUMMARY (optional).

Every section is guarded: a reporter crash must never hide the underlying
Gradle failure again (the heredoc version died silently on CI-only data).
"""
import glob
import os
import re
import sys
import traceback
import xml.etree.ElementTree as ET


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
    # NOTE: never put free text in workflow-command properties — titles with
    # spaces silently fail GitHub's command parser and the annotation is
    # dropped (verified on CI: plain ::error:: lands, title=... vanishes).
    props = []
    if file:
        props.append("file=" + rel(file))
    if line:
        props.append("line=" + str(line))
    if col:
        props.append("col=" + str(col))
    text = (title + ": " + msg) if title else msg
    if props:
        # Workflow-command syntax requires "::" before the message even with
        # properties; a single ":" makes the runner drop the command silently.
        print("::" + level + " " + ",".join(props) + "::" + esc(text), flush=True)
    else:
        print("::" + level + "::" + esc(text), flush=True)


errors = []
log_text = ""


def guarded(section_name, fn):
    """Run fn(); on exception, surface the traceback tail as an error and continue."""
    try:
        fn()
    except Exception:
        tail = "\n".join(traceback.format_exc().splitlines()[-6:])
        emit("error", "", "", "", "Reporter section crashed: " + section_name, tail)


def collect_compiler_errors():
    global log_text
    if os.path.exists("gradle-build.log"):
        with open("gradle-build.log", errors="replace") as fh:
            log_text = fh.read()
    for m in re.finditer(r"^e:\s+file://(\S+?):(\d+):(\d+)[:\s]+(.*)$", log_text, re.M):
        errors.append((m.group(1), m.group(2), m.group(3), "Kotlin compile", m.group(4)))
    for m in re.finditer(r"^(/.*?\.(?:java|kt))\:(\d+)\:(?:\d+\:)?\s*error\:\s*(.*)$", log_text, re.M):
        errors.append((m.group(1), m.group(2), "", "Java compile", m.group(3)))


def collect_lint_errors():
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


def collect_test_errors():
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


def write_summary():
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


def main():
    print("::warning::reporter-started", flush=True)
    guarded("compiler", collect_compiler_errors)
    guarded("lint", collect_lint_errors)
    guarded("tests", collect_test_errors)

    for file, line, col, title, msg in errors:
        emit("error", file, line, col, title, msg)

    guarded("summary", write_summary)

    # GRADLE_EXIT can arrive empty (step outputs are unreliable here), so also
    # treat an explicit BUILD FAILED in the log as a Gradle failure.
    gradle_failed = (
        os.environ.get("GRADLE_EXIT", "0") not in ("", "0")
        or "BUILD FAILED" in log_text
    )
    if gradle_failed or errors:
        emit("error", "", "", "", "Gradle diagnostics",
             "gradle_exit=" + str(os.environ.get("GRADLE_EXIT")) +
             " parsed_errors=" + str(len(errors)))
    if gradle_failed:
        # Always surface the raw tail: failures matching no parser (manifest
        # merger, lint crash, daemon OOM, ...) stay diagnosable from here.
        for tline in log_text.splitlines()[-40:]:
            stripped = tline.strip()
            if stripped:
                emit("error", "", "", "", "Gradle tail", stripped[:300])
    return 1 if (gradle_failed or errors) else 0


if __name__ == "__main__":
    try:
        sys.exit(main())
    except Exception:
        tail = "\n".join(traceback.format_exc().splitlines()[-6:])
        emit("error", "", "", "", "Reporter crashed", tail)
        sys.exit(1)
