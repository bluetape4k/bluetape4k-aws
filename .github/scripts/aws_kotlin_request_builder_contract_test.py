#!/usr/bin/env python3
"""Check that every aws-kotlin RequestOf helper exposes a builder callback."""

from __future__ import annotations

import re
from pathlib import Path


ROOT = Path(__file__).resolve().parents[2]
SOURCE_ROOT = ROOT / "aws-kotlin/src/main/kotlin"
DECLARATION = re.compile(
    r"^\s*(?:public\s+)?(?:suspend\s+)?(?:inline\s+)?fun\s+(?P<name>\w*RequestOf)\s*\("
)


def request_helpers() -> list[tuple[Path, int, str, str]]:
    helpers: list[tuple[Path, int, str, str]] = []
    for path in sorted(SOURCE_ROOT.rglob("*.kt")):
        lines = path.read_text(encoding="utf-8").splitlines()
        for index, line in enumerate(lines):
            match = DECLARATION.match(line)
            if match is None:
                continue

            signature = line
            cursor = index + 1
            while "):" not in signature and cursor < len(lines):
                signature += " " + lines[cursor]
                cursor += 1
            helpers.append((path, index + 1, match.group("name"), signature))
    return helpers


def main() -> None:
    helpers = request_helpers()
    if not helpers:
        raise AssertionError(f"no RequestOf helpers found under {SOURCE_ROOT}")

    missing = [
        f"{path.relative_to(ROOT)}:{line}:{name}"
        for path, line, name, signature in helpers
        if "builder:" not in signature
    ]
    if missing:
        raise AssertionError(
            "RequestOf helpers missing trailing builder callback:\n- " + "\n- ".join(missing)
        )

    print(f"AWS Kotlin Request builder contract passed: {len(helpers)} helpers checked")


if __name__ == "__main__":
    main()
