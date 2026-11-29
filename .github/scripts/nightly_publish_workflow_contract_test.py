#!/usr/bin/env python3
"""Check that Nightly scope and SNAPSHOT publication gates stay explicit."""

from __future__ import annotations

import re
from pathlib import Path


ROOT = Path(__file__).resolve().parents[2]
NIGHTLY = ROOT / ".github/workflows/nightly-tests.yml"
PUBLISH = ROOT / ".github/workflows/publish-snapshot.yml"
CI = ROOT / ".github/workflows/ci.yml"


def job_block(workflow: str, job_name: str) -> str:
    match = re.search(
        rf"(?ms)^  {re.escape(job_name)}:\n(?P<body>.*?)(?=^  [a-zA-Z0-9_-]+:\n|\Z)",
        workflow,
    )
    if match is None:
        raise AssertionError(f"missing workflow job: {job_name}")
    return match.group("body")


def assert_ci_runs_contract(nightly_contract: str, ci: str) -> None:
    changes = job_block(ci, "changes")
    command = f"python3 .github/scripts/{Path(nightly_contract).name}"
    if command not in changes:
        raise AssertionError(f"changes job must run {command}")


def assert_nightly_scope(nightly: str) -> None:
    run_name = re.search(r"^run-name:\s+Nightly / \$\{\{(?P<expr>.+)\}\}\s*$", nightly, re.MULTILINE)
    if run_name is None:
        raise AssertionError("Nightly must label each run with its resolved scope")
    expression = run_name.group("expr")
    for marker in (
        "inputs.scope",
        "github.event.schedule",
        "'23 19 * * 0'",
        "'full'",
        "'smoke'",
    ):
        if marker not in expression:
            raise AssertionError(f"Nightly run-name scope expression is missing {marker}")

    status = job_block(nightly, "nightly-status")
    scope = re.search(r"^          SCOPE: (?P<value>.+)$", status, re.MULTILINE)
    if scope is None:
        raise AssertionError("Nightly Status must expose the resolved scope")
    for marker in ("inputs.scope", "github.event.schedule", "'23 19 * * 0'", "'full'", "'smoke'"):
        if marker not in scope.group("value"):
            raise AssertionError(f"Nightly Status scope expression is missing {marker}")

    full_gate = re.search(
        r'(?ms)^          (?:if|elif) \[ "\$SCOPE" = "full" \]; then\n(?P<body>.*?)(?=^          else\n)',
        status,
    )
    if full_gate is None:
        raise AssertionError("Nightly Status must have an explicit full-scope gate")
    if 'if [ "$SCOPE" != "full" ] && [ "$SCOPE" != "smoke" ]; then' not in status:
        raise AssertionError("Nightly Status must fail closed for an unknown scope")
    if not re.search(r"grep -qE ['\"]failure\|cancelled\|skipped", full_gate.group("body")):
        raise AssertionError("full Nightly must reject failure, cancellation, and skipped jobs")

    smoke_gate = re.search(r"(?ms)^          else\n(?P<body>.*?)(?=^          fi\n)", status)
    if smoke_gate is None:
        raise AssertionError("Nightly Status must retain a smoke-scope gate")
    if not re.search(r"grep -qE ['\"]failure\|cancelled", smoke_gate.group("body")):
        raise AssertionError("smoke Nightly must reject failed or cancelled jobs")


def assert_publish_scope(publish: str) -> None:
    dispatch = re.search(
        r"(?ms)^  workflow_dispatch:\n(?P<body>.*?)(?=^[a-zA-Z][^\n]*:\n|\Z)",
        publish,
    )
    if dispatch is None:
        raise AssertionError("Publish Snapshot must expose an explicit manual scope")
    dispatch_body = dispatch.group("body")
    for marker in ("scope:", "required: true", "type: choice", "- full"):
        if marker not in dispatch_body:
            raise AssertionError(f"Publish Snapshot manual scope is missing {marker}")
    if "- smoke" in dispatch_body:
        raise AssertionError("Publish Snapshot manual scope must not offer smoke")

    publish_job = job_block(publish, "publish")
    if "github.event_name == 'workflow_dispatch' && inputs.scope == 'full'" not in publish_job:
        raise AssertionError("manual SNAPSHOT publication must require scope=full")
    if "github.event.workflow_run.conclusion == 'success'" not in publish_job:
        raise AssertionError("workflow_run publication must require a successful Nightly")
    if "github.event.workflow_run.display_title == 'Nightly / full'" not in publish_job:
        raise AssertionError("workflow_run publication must require the full Nightly marker")
    if "github.event_name == 'workflow_dispatch' ||" in publish_job:
        raise AssertionError("manual dispatch must not bypass the explicit scope gate")


def main() -> None:
    nightly = NIGHTLY.read_text(encoding="utf-8")
    publish = PUBLISH.read_text(encoding="utf-8")
    ci = CI.read_text(encoding="utf-8")
    assert_ci_runs_contract(str(Path(__file__)), ci)
    assert_nightly_scope(nightly)
    assert_publish_scope(publish)
    print("Nightly and SNAPSHOT publication workflow contract passed")


if __name__ == "__main__":
    main()
