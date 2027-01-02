#!/usr/bin/env python3
# Copyright 2026 Tobias Hofmann
# SPDX-License-Identifier: Apache-2.0
"""Checks llms.txt against the format of https://llmstxt.org/ and verifies its links.

Links to files on main are checked against the working tree. With --online, all links are also
requested and the copy on the website has to match.

Usage: check_llms_txt.py [--online]
"""

import re
import sys
import urllib.request
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
RAW_PREFIX = "https://raw.githubusercontent.com/tobiashofmann/sipoc/main/"
WEBSITE_COPY = "https://tobiashofmann.github.io/sipoc/llms.txt"
LINK_ITEM = re.compile(r"- \[[^\]]+\]\((https://[^)\s]+)\)(: .+)?")


def fetch(url):
    with urllib.request.urlopen(url, timeout=20) as response:
        return response.read().decode("utf-8")


def check(text, online):
    errors = []
    lines = [line for line in text.splitlines() if line.strip()]
    if not lines or not lines[0].startswith("# "):
        errors.append("must start with an H1")
    if len(lines) < 2 or not lines[1].startswith("> "):
        errors.append("the H1 must be followed by a blockquote summary")
    if sum(line.startswith("# ") for line in lines) > 1:
        errors.append("must contain only one H1")

    urls = []
    section = None
    for line in lines:
        if line.startswith("## "):
            section = line[3:]
        elif section:
            match = LINK_ITEM.fullmatch(line)
            if match:
                urls.append(match.group(1))
            else:
                errors.append(f"section '{section}': not a link with an absolute URL: {line}")
    if not urls:
        errors.append("must contain at least one section with links")

    for url in urls:
        if url.startswith(RAW_PREFIX) and not (ROOT / url.removeprefix(RAW_PREFIX)).is_file():
            errors.append(f"linked file does not exist: {url}")
        if online:
            try:
                fetch(url)
            except OSError as error:
                errors.append(f"cannot load {url}: {error}")
    if online:
        try:
            if fetch(WEBSITE_COPY) != text:
                errors.append(f"{WEBSITE_COPY} differs from llms.txt")
        except OSError as error:
            errors.append(f"cannot load {WEBSITE_COPY}: {error}")
    return errors


if __name__ == "__main__":
    problems = check((ROOT / "llms.txt").read_text(encoding="utf-8"), "--online" in sys.argv[1:])
    for problem in problems:
        print(f"llms.txt: {problem}", file=sys.stderr)
    if problems:
        sys.exit(1)
    print("llms.txt is valid")
