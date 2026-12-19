#!/usr/bin/env python3
"""Prepend the Kotlin and Compose Multiplatform versions a release was built with to its notes.

A library built with a newer Kotlin forces that kotlin-stdlib on its consumers, so every release
states the toolchain and the minimum consumer Kotlin version, and names the previous release's
toolchain so a move is visible. The versions come from `gradle/libs.versions.toml` at the release
tag and at the previous bare SemVer tag. Running it again replaces the block instead of adding one.

Usage: release_compatibility_note.py TAG < notes.md > notes-with-compatibility.md
"""

import argparse
import re
import subprocess
import sys
import tomllib
from dataclasses import dataclass
from typing import Callable, Iterable, Optional

CATALOG = "gradle/libs.versions.toml"
HEADING = "## Compatibility"
SEMVER = re.compile(r"^(\d+)\.(\d+)\.(\d+)$")


@dataclass(frozen=True)
class Toolchain:
    kotlin: str
    compose: str

    def describe(self) -> str:
        return f"Kotlin {self.kotlin} and Compose Multiplatform {self.compose}"


def parse_toolchain(catalog: str) -> Toolchain:
    versions = tomllib.loads(catalog)["versions"]
    return Toolchain(kotlin=versions["kotlin"], compose=versions["compose"])


def semver_key(tag: str) -> tuple[int, int, int]:
    match = SEMVER.match(tag)
    if match is None:
        raise ValueError(f"{tag} is not bare SemVer")
    major, minor, patch = match.groups()
    return int(major), int(minor), int(patch)


def previous_tag(tag: str, tags: Iterable[str]) -> Optional[str]:
    current = semver_key(tag)
    earlier = [candidate for candidate in tags if SEMVER.match(candidate) and semver_key(candidate) < current]
    return max(earlier, key=semver_key, default=None)


def compatibility_block(current: Toolchain, previous: Optional[Toolchain], previous_tag_name: Optional[str]) -> str:
    built_with = f"Built with {current.describe()}"
    if previous is not None and previous_tag_name is not None:
        if previous == current:
            built_with += f" (unchanged from {previous_tag_name})"
        else:
            built_with += f" (previously {previous.describe()} in {previous_tag_name})"
    return (
        f"{HEADING}\n\n"
        f"{built_with}. Use Kotlin {current.kotlin} or newer. JVM and Android projects one Kotlin minor "
        f"release behind may still compile, but Gradle resolves kotlin-stdlib {current.kotlin} for them; "
        "that setup is not tested.\n"
    )


def without_compatibility_block(notes: str) -> str:
    output: list[str] = []
    skipping = False
    for line in notes.splitlines():
        if line.strip() == HEADING:
            skipping = True
            continue
        if skipping and (line.startswith("## ") or line.startswith("# ")):
            skipping = False
        if not skipping:
            output.append(line)
    return "\n".join(output).lstrip("\n")


def with_compatibility(notes: str, block: str) -> str:
    rest = without_compatibility_block(notes)
    if not rest.strip():
        return block
    trailing_newline = "\n" if notes.endswith("\n") else ""
    return f"{block}\n{rest}{trailing_newline}"


def git_catalog(ref: str) -> str:
    return subprocess.run(
        ["git", "show", f"{ref}:{CATALOG}"], check=True, capture_output=True, text=True
    ).stdout


def git_tags() -> list[str]:
    return subprocess.run(["git", "tag", "--list"], check=True, capture_output=True, text=True).stdout.split()


def annotate(
    notes: str,
    tag: str,
    read_catalog: Callable[[str], str] = git_catalog,
    list_tags: Callable[[], list[str]] = git_tags,
) -> str:
    current = parse_toolchain(read_catalog(tag))
    previous_name = previous_tag(tag, list_tags())
    previous = None
    if previous_name is not None:
        try:
            previous = parse_toolchain(read_catalog(previous_name))
        except (subprocess.CalledProcessError, tomllib.TOMLDecodeError, KeyError) as error:
            print(f"Could not read the toolchain of {previous_name}: {error}", file=sys.stderr)
            previous_name = None
    return with_compatibility(notes, compatibility_block(current, previous, previous_name))


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description="Prepend a Compatibility section to release notes.")
    parser.add_argument("tag", help="Bare SemVer release tag, such as 1.2.3")
    arguments = parser.parse_args()
    sys.stdout.write(annotate(sys.stdin.read(), arguments.tag))
