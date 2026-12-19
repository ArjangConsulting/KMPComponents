import json
import tempfile
import unittest
import urllib.error
from pathlib import Path

from wait_for_maven_central import published_modules, read_group, wait_for_release

REPOSITORY = "https://repo.example.test/maven2/"
BASE = f"{REPOSITORY}com/example/lib"


def root_module(artifact: str, version: str, platforms: list[str]) -> bytes:
    variants = [{"name": "metadataApiElements"}]
    for platform in platforms:
        variants.append(
            {
                "name": f"{platform}ApiElements-published",
                "available-at": {
                    "url": f"../../{artifact}-{platform}/{version}/{artifact}-{platform}-{version}.module",
                    "group": "com.example.lib",
                    "module": f"{artifact}-{platform}",
                    "version": version,
                },
            }
        )
    return json.dumps({"variants": variants}).encode()


def release_files(artifact: str, version: str, platforms: list[str]) -> dict[str, bytes]:
    files = {
        f"{BASE}/{artifact}/{version}/{artifact}-{version}.pom": b"<project/>",
        f"{BASE}/{artifact}/{version}/{artifact}-{version}.module": root_module(artifact, version, platforms),
    }
    for platform in platforms:
        files[f"{BASE}/{artifact}-{platform}/{version}/{artifact}-{platform}-{version}.module"] = b"{}"
    return files


class FakeRepository:
    """Serves `files`; each URL in `delays` answers 404 for that many requests first."""

    def __init__(self, files: dict[str, bytes], delays: dict[str, int] | None = None) -> None:
        self.files = files
        self.delays = dict(delays or {})
        self.requests: list[str] = []

    def open(self, url: str) -> bytes:
        self.requests.append(url)
        if self.delays.get(url, 0) > 0:
            self.delays[url] -= 1
            raise urllib.error.HTTPError(url, 404, "Not Found", {}, None)
        if url not in self.files:
            raise urllib.error.HTTPError(url, 404, "Not Found", {}, None)
        return self.files[url]


class FakeClock:
    def __init__(self) -> None:
        self.now = 0.0
        self.sleeps: list[float] = []

    def time(self) -> float:
        return self.now

    def sleep(self, seconds: float) -> None:
        self.sleeps.append(seconds)
        self.now += seconds


class WaitForReleaseTest(unittest.TestCase):
    def wait(self, repository: FakeRepository, clock: FakeClock, timeout: float = 600) -> bool:
        return wait_for_release(
            "1.2.3",
            "com.example.lib",
            ["core", "extras"],
            repository=REPOSITORY,
            timeout=timeout,
            interval=60,
            opener=repository.open,
            sleep=clock.sleep,
            clock=clock.time,
            log=lambda _: None,
        )

    def test_succeeds_without_sleeping_when_everything_resolves(self) -> None:
        files = release_files("core", "1.2.3", ["jvm", "android"]) | release_files("extras", "1.2.3", ["jvm"])
        repository = FakeRepository(files)
        clock = FakeClock()

        self.assertTrue(self.wait(repository, clock))
        self.assertEqual(clock.sleeps, [])
        self.assertEqual(sorted(repository.requests), sorted(files))

    def test_waits_for_a_platform_module_listed_in_available_at(self) -> None:
        files = release_files("core", "1.2.3", ["jvm", "android"]) | release_files("extras", "1.2.3", ["jvm"])
        late = f"{BASE}/core-android/1.2.3/core-android-1.2.3.module"
        repository = FakeRepository(files, delays={late: 2})
        clock = FakeClock()

        self.assertTrue(self.wait(repository, clock))
        self.assertEqual(clock.sleeps, [60, 60])
        self.assertEqual(repository.requests.count(late), 3)
        root_pom = f"{BASE}/core/1.2.3/core-1.2.3.pom"
        self.assertEqual(repository.requests.count(root_pom), 1)

    def test_fails_after_the_timeout_when_a_file_never_resolves(self) -> None:
        files = release_files("core", "1.2.3", ["jvm"])
        repository = FakeRepository(files)
        clock = FakeClock()

        self.assertFalse(self.wait(repository, clock, timeout=150))
        self.assertEqual(clock.sleeps, [60, 60, 30])
        self.assertEqual(clock.now, 150)

    def test_retries_a_malformed_root_module(self) -> None:
        files = release_files("core", "1.2.3", ["jvm"]) | release_files("extras", "1.2.3", ["jvm"])
        module_url = f"{BASE}/core/1.2.3/core-1.2.3.module"
        good = files[module_url]
        files[module_url] = b"{not json"
        repository = FakeRepository(files)
        clock = FakeClock()
        original_sleep = clock.sleep

        def sleep_then_fix(seconds: float) -> None:
            files[module_url] = good
            original_sleep(seconds)

        clock.sleep = sleep_then_fix
        self.assertTrue(self.wait(repository, clock))
        self.assertEqual(clock.sleeps, [60])

    def test_treats_network_errors_as_not_resolved(self) -> None:
        files = release_files("core", "1.2.3", ["jvm"]) | release_files("extras", "1.2.3", ["jvm"])
        flaky = f"{BASE}/extras/1.2.3/extras-1.2.3.pom"
        failures = [urllib.error.URLError("connection reset")]
        repository = FakeRepository(files)

        def opener(url: str) -> bytes:
            if url == flaky and failures:
                raise failures.pop()
            return repository.open(url)

        clock = FakeClock()
        resolved = wait_for_release(
            "1.2.3",
            "com.example.lib",
            ["core", "extras"],
            repository=REPOSITORY,
            timeout=600,
            interval=60,
            opener=opener,
            sleep=clock.sleep,
            clock=clock.time,
            log=lambda _: None,
        )
        self.assertTrue(resolved)
        self.assertEqual(clock.sleeps, [60])


class ProjectLayoutTest(unittest.TestCase):
    def test_reads_group_and_published_modules(self) -> None:
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            (root / "build.gradle.kts").write_text('allprojects {\n    group = "com.example.lib"\n}\n')
            for name, properties in {
                "core": "POM_NAME=Core\n",
                "extras": "POM_NAME=Extras\n",
                "sample": "org.gradle.jvmargs=-Xmx2g\n",
            }.items():
                (root / name).mkdir()
                (root / name / "gradle.properties").write_text(properties)

            self.assertEqual(read_group(root), "com.example.lib")
            self.assertEqual(published_modules(root), ["core", "extras"])

    def test_reads_this_repository(self) -> None:
        root = Path(__file__).resolve().parent.parent
        self.assertEqual(published_modules(root), ["components", "components-image"])
        self.assertTrue(read_group(root))


if __name__ == "__main__":
    unittest.main()
