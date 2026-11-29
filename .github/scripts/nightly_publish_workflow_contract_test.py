#!/usr/bin/env python3
"""Check that Nightly scope and SNAPSHOT publication gates stay explicit."""

from __future__ import annotations

import re
from pathlib import Path


ROOT = Path(__file__).resolve().parents[2]
NIGHTLY = ROOT / ".github/workflows/nightly-tests.yml"
PUBLISH = ROOT / ".github/workflows/publish-snapshot.yml"
CI = ROOT / ".github/workflows/ci.yml"
REQUIRED_NIGHTLY_JOBS = {
    "build",
    "test-aws",
    "test-aws-kotlin",
    "test-aws-exposed",
    "test-aws-spring-boot",
    "test-aws-ktor",
    "test-examples",
    "coverage-report",
}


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

    dispatch = re.search(
        r"(?ms)^  workflow_dispatch:\n(?P<body>.*?)(?=^[a-zA-Z][^\n]*:\n|\Z)",
        nightly,
    )
    if dispatch is None:
        raise AssertionError("Nightly must expose an explicit manual scope")
    dispatch_body = dispatch.group("body")
    for marker in ("scope:", "required: true", "type: choice", "- smoke", "- full"):
        if marker not in dispatch_body:
            raise AssertionError(f"Nightly manual scope is missing {marker}")

    status = job_block(nightly, "nightly-status")
    needs = re.search(r"(?ms)^    needs:\n(?P<body>(?:      - [^\n]+\n)+)", status)
    if needs is None:
        raise AssertionError("Nightly Status must declare its required jobs")
    actual_jobs = set(re.findall(r"^      - ([a-zA-Z0-9_-]+)$", needs.group("body"), re.MULTILINE))
    if actual_jobs != REQUIRED_NIGHTLY_JOBS:
        raise AssertionError(
            f"Nightly Status required jobs changed: expected {sorted(REQUIRED_NIGHTLY_JOBS)}, got {sorted(actual_jobs)}"
        )
    if re.search(r"^    if: always\(\)$", status, re.MULTILINE) is None:
        raise AssertionError("Nightly Status must inspect every required job result")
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
    full_gate_body = "\n".join(
        line.split("#", 1)[0]
        for line in full_gate.group("body").splitlines()
        if not line.lstrip().startswith("#")
    )
    if 'if echo "$RESULTS" | grep -qE "failure|cancelled|skipped"; then' not in full_gate_body:
        raise AssertionError("full Nightly must reject failure, cancellation, and skipped jobs")
    if "exit 1" not in full_gate_body:
        raise AssertionError("full Nightly must fail the status job on invalid results")

    smoke_gate = re.search(r"(?ms)^          else\n(?P<body>.*?)(?=^          fi\n)", status)
    if smoke_gate is None:
        raise AssertionError("Nightly Status must retain a smoke-scope gate")
    smoke_gate_body = "\n".join(
        line.split("#", 1)[0]
        for line in smoke_gate.group("body").splitlines()
        if not line.lstrip().startswith("#")
    )
    if 'if echo "$RESULTS" | grep -qE "failure|cancelled"; then' not in smoke_gate_body:
        raise AssertionError("smoke Nightly must reject failed or cancelled jobs")
    if "exit 1" not in smoke_gate_body:
        raise AssertionError("smoke Nightly must fail the status job on invalid results")


def assert_nightly_negative_guards(nightly: str) -> None:
    status_marker = "  nightly-status:\n"
    if status_marker not in nightly:
        raise AssertionError("Nightly Status marker is missing")
    prefix, status = nightly.split(status_marker, 1)

    mutations = {
        "status can be skipped": prefix + status_marker + status.replace("    if: always()", "    if: false()", 1),
        "full result check is inverted": prefix + status_marker + status.replace(
            'if echo "$RESULTS" | grep -qE "failure|cancelled|skipped"; then',
            'if ! echo "$RESULTS" | grep -qE "failure|cancelled|skipped"; then',
            1,
        ),
        "skipped marker is only a comment": prefix + status_marker + status.replace(
            'if echo "$RESULTS" | grep -qE "failure|cancelled|skipped"; then',
            'if echo "$RESULTS" | grep -qE "failure|cancelled" # skipped; then',
            1,
        ),
    }
    for description, mutation in mutations.items():
        if mutation == nightly:
            raise AssertionError(f"negative guard mutation did not apply: {description}")
        try:
            assert_nightly_scope(mutation)
        except AssertionError:
            continue
        raise AssertionError(f"contract test failed to reject mutation: {description}")


def assert_publish_scope(publish: str) -> None:
    if re.search(r"(?m)^  workflow_dispatch:", publish):
        raise AssertionError("Publish Snapshot must not have a direct manual bypass")

    publish_job = job_block(publish, "publish")
    if "github.event_name == 'workflow_dispatch'" in publish_job:
        raise AssertionError("Publish Snapshot must not branch around the Nightly evidence gate")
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
    assert_nightly_negative_guards(nightly)
    assert_publish_scope(publish)
    print("Nightly and SNAPSHOT publication workflow contract passed")


if __name__ == "__main__":
    main()
