import unittest

from release_compatibility_note import annotate, previous_tag

URL = "https://github.com/example/library"
NOTES = (
    f"## [1.3.0]({URL}/compare/1.2.0...1.3.0) (2026-01-02)\n\n"
    "### Features\n\n"
    f"* add a widget ([#7]({URL}/issues/7)) ([abc1234]({URL}/commit/abc1234))\n"
)


def catalog(kotlin: str, compose: str) -> str:
    return f'[versions]\nagp = "9.1.1"\nkotlin = "{kotlin}"\ncompose = "{compose}"\n\n[libraries]\n'


class ReleaseCompatibilityNoteTest(unittest.TestCase):
    def annotate(
        self, notes: str, catalogs: dict[str, str], tag: str = "1.3.0", consumer_kotlin: str | None = None
    ) -> str:
        return annotate(
            notes,
            tag,
            read_catalog=catalogs.__getitem__,
            list_tags=lambda: list(catalogs),
            read_consumer_kotlin=lambda _: consumer_kotlin,
        )

    def test_names_the_previous_toolchain_when_it_moved(self) -> None:
        catalogs = {"1.2.0": catalog("2.4.21", "1.12.2"), "1.3.0": catalog("2.5.0", "1.12.2")}

        self.assertEqual(
            self.annotate(NOTES, catalogs),
            "## Compatibility\n\n"
            "Built with Kotlin 2.5.0 and Compose Multiplatform 1.12.2 (previously Kotlin 2.4.21 and "
            "Compose Multiplatform 1.12.2 in 1.2.0). Use Kotlin 2.5.0 or newer. JVM and Android projects one "
            "Kotlin minor release behind may still compile, but Gradle resolves kotlin-stdlib 2.5.0 for them; "
            "that setup is not tested.\n\n" + NOTES,
        )

    def test_says_unchanged_when_the_toolchain_did_not_move(self) -> None:
        catalogs = {"1.2.0": catalog("2.5.0", "1.12.2"), "1.3.0": catalog("2.5.0", "1.12.2")}

        result = self.annotate(NOTES, catalogs)

        self.assertIn("Built with Kotlin 2.5.0 and Compose Multiplatform 1.12.2 (unchanged from 1.2.0).", result)

    def test_names_the_consumer_kotlin_that_ci_compiles(self) -> None:
        result = self.annotate("", {"1.3.0": catalog("2.5.0", "1.12.2")}, consumer_kotlin="2.4.21")

        self.assertIn("CI compiles a JVM consumer of `components` on Kotlin 2.4.21;", result)
        self.assertNotIn("that setup is not tested", result)

    def test_first_release_has_no_comparison(self) -> None:
        result = self.annotate(NOTES, {"1.3.0": catalog("2.5.0", "1.12.2")})

        self.assertIn("Built with Kotlin 2.5.0 and Compose Multiplatform 1.12.2. Use Kotlin 2.5.0", result)

    def test_running_twice_keeps_one_block(self) -> None:
        catalogs = {"1.2.0": catalog("2.4.21", "1.12.2"), "1.3.0": catalog("2.5.0", "1.12.2")}

        once = self.annotate(NOTES, catalogs)
        catalogs["1.3.0"] = catalog("2.5.10", "1.12.2")
        twice = self.annotate(once, catalogs)

        self.assertEqual(twice.count("## Compatibility"), 1)
        self.assertIn("Use Kotlin 2.5.10 or newer", twice)
        self.assertTrue(twice.endswith(NOTES))

    def test_empty_notes_get_only_the_block(self) -> None:
        result = self.annotate("", {"1.3.0": catalog("2.5.0", "1.12.2")})

        self.assertTrue(result.startswith("## Compatibility\n\n"))
        self.assertTrue(result.endswith("that setup is not tested.\n"))

    def test_unreadable_previous_catalog_drops_the_comparison(self) -> None:
        catalogs = {"1.2.0": "[plugins]\n", "1.3.0": catalog("2.5.0", "1.12.2")}

        result = self.annotate(NOTES, catalogs)

        self.assertIn("Compose Multiplatform 1.12.2. Use Kotlin", result)


class PreviousTagTest(unittest.TestCase):
    def test_picks_the_highest_earlier_semver_tag(self) -> None:
        tags = ["0.9.0", "0.10.0", "0.10.1", "0.11.0", "v0.10.2", "nightly"]

        self.assertEqual(previous_tag("0.11.0", tags), "0.10.1")
        self.assertIsNone(previous_tag("0.9.0", tags))


if __name__ == "__main__":
    unittest.main()
