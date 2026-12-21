import re
import tomllib
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent


def minor(version: str) -> tuple[int, int]:
    major, minor_number = version.split(".")[:2]
    return int(major), int(minor_number)


class ConsumerCheckVersionTest(unittest.TestCase):
    def test_consumer_is_one_kotlin_minor_behind_the_library(self) -> None:
        catalog = tomllib.loads((ROOT / "gradle/libs.versions.toml").read_text())
        properties = (ROOT / "consumer-check/gradle.properties").read_text()
        consumer = re.search(r"(?m)^consumerKotlin=(\S+)$", properties)
        assert consumer is not None
        library_major, library_minor = minor(catalog["versions"]["kotlin"])

        # A new major has no computable predecessor, so it only has to be older.
        if library_minor == 0:
            self.assertLess(minor(consumer[1]), (library_major, library_minor))
        else:
            self.assertEqual(minor(consumer[1]), (library_major, library_minor - 1))


if __name__ == "__main__":
    unittest.main()
