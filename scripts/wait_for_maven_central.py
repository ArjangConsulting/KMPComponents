#!/usr/bin/env python3
"""Wait until a release's artifacts resolve from Maven Central.

The Central Portal accepts a deployment minutes before its files reach repo1.maven.org, so a build
that adds the new version right after `publishAndReleaseToMavenCentral` can still fail to resolve
it. `release.yml` runs this script between publishing and making the GitHub release public.

For every published module (a directory whose `gradle.properties` sets `POM_NAME`) it waits for the
root `.pom` and `.module` files and for every platform module the root `.module` lists under
`available-at`. The group comes from `group = "..."` in the root `build.gradle.kts`.

Usage: wait_for_maven_central.py VERSION [--timeout SECONDS] [--interval SECONDS]
Exits 0 once every file resolves, and 1 with the missing URLs when the timeout passes first.
"""

import argparse
import json
import re
import sys
import time
import urllib.error
import urllib.parse
import urllib.request
from pathlib import Path
from typing import Callable, Iterable, Optional

DEFAULT_REPOSITORY = "https://repo1.maven.org/maven2/"
USER_AGENT = "release-wait-for-maven-central"
SEMVER = re.compile(r"^\d+\.\d+\.\d+$")
GROUP = re.compile(r'^\s*group\s*=\s*"(?P<group>[^"]+)"', re.MULTILINE)
POM_NAME = re.compile(r"^POM_NAME=", re.MULTILINE)

Opener = Callable[[str], bytes]


def read_group(root: Path) -> str:
    match = GROUP.search((root / "build.gradle.kts").read_text(encoding="utf-8"))
    if match is None:
        raise ValueError("No group = \"...\" assignment in build.gradle.kts")
    return match.group("group")


def published_modules(root: Path) -> list[str]:
    modules = []
    for properties in sorted(root.glob("*/gradle.properties")):
        if POM_NAME.search(properties.read_text(encoding="utf-8")):
            modules.append(properties.parent.name)
    if not modules:
        raise ValueError("No module directory has a gradle.properties that sets POM_NAME")
    return modules


def root_file_base(repository: str, group: str, artifact: str, version: str) -> str:
    base = repository if repository.endswith("/") else repository + "/"
    return f"{base}{group.replace('.', '/')}/{artifact}/{version}/{artifact}-{version}"


def available_at_urls(module_url: str, module_json: bytes) -> list[str]:
    metadata = json.loads(module_json)
    urls = []
    for variant in metadata.get("variants", []):
        target = variant.get("available-at")
        if target is None:
            continue
        url = urllib.parse.urljoin(module_url, target["url"])
        if url not in urls:
            urls.append(url)
    return urls


def http_get(url: str) -> bytes:
    request = urllib.request.Request(url, headers={"User-Agent": USER_AGENT})
    with urllib.request.urlopen(request, timeout=30) as response:
        return response.read()


def fetch(url: str, opener: Opener) -> Optional[bytes]:
    try:
        return opener(url)
    except (urllib.error.URLError, OSError):
        return None


def missing_files(
    repository: str,
    group: str,
    artifacts: Iterable[str],
    version: str,
    resolved: dict[str, bytes],
    opener: Opener,
) -> list[str]:
    """Checks every file not yet in `resolved`, records the ones that answer, returns the rest."""
    missing: list[str] = []

    def check(url: str) -> Optional[bytes]:
        if url not in resolved:
            body = fetch(url, opener)
            if body is None:
                missing.append(url)
                return None
            resolved[url] = body
        return resolved[url]

    for artifact in artifacts:
        base = root_file_base(repository, group, artifact, version)
        check(f"{base}.pom")
        module_url = f"{base}.module"
        module_json = check(module_url)
        if module_json is None:
            continue
        try:
            targets = available_at_urls(module_url, module_json)
        except (ValueError, KeyError, TypeError):
            # A truncated or malformed response is retried on the next round.
            del resolved[module_url]
            missing.append(module_url)
            continue
        for target in targets:
            check(target)
    return missing


def wait_for_release(
    version: str,
    group: str,
    artifacts: list[str],
    *,
    repository: str = DEFAULT_REPOSITORY,
    timeout: float,
    interval: float,
    opener: Opener = http_get,
    sleep: Callable[[float], None] = time.sleep,
    clock: Callable[[], float] = time.monotonic,
    log: Callable[[str], None] = print,
) -> bool:
    deadline = clock() + timeout
    resolved: dict[str, bytes] = {}
    while True:
        missing = missing_files(repository, group, artifacts, version, resolved, opener)
        if not missing:
            log(f"All {len(resolved)} files for {version} resolve from {repository}")
            return True
        remaining = deadline - clock()
        if remaining <= 0:
            log(f"Timed out; {len(missing)} files for {version} still do not resolve:")
            for url in missing:
                log(f"  {url}")
            return False
        log(f"{len(missing)} files for {version} do not resolve yet; checking again in {interval:g}s")
        sleep(min(interval, remaining))


def main(argv: list[str]) -> int:
    parser = argparse.ArgumentParser(description="Wait until a release resolves from Maven Central.")
    parser.add_argument("version", help="Bare SemVer version, such as 1.2.3")
    parser.add_argument("--timeout", type=float, default=5400, help="Seconds to wait (default 5400)")
    parser.add_argument("--interval", type=float, default=60, help="Seconds between checks (default 60)")
    parser.add_argument("--repository", default=DEFAULT_REPOSITORY, help="Maven repository base URL")
    parser.add_argument("--root", type=Path, default=Path(__file__).resolve().parent.parent, help="Repository root")
    args = parser.parse_args(argv)
    if not SEMVER.match(args.version):
        parser.error(f"version {args.version} must be bare SemVer")
    group = read_group(args.root)
    artifacts = published_modules(args.root)
    print(f"Waiting for {group}:{{{','.join(artifacts)}}}:{args.version} on {args.repository}")
    resolved = wait_for_release(
        args.version,
        group,
        artifacts,
        repository=args.repository,
        timeout=args.timeout,
        interval=args.interval,
    )
    return 0 if resolved else 1


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
