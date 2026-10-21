"""Verify the approved lightweight hexagonal Gradle dependency direction."""

from pathlib import Path
import re
import sys


ROOT = Path(__file__).resolve().parents[1]
FORBIDDEN = {
    "domain": {"application", "adapters", "presentation", "app"},
    "application": {"adapters", "presentation", "app"},
    "adapters": {"presentation", "app"},
    "presentation": {"adapters", "app"},
}
PROJECT_REFERENCE = re.compile(r"project\(\s*[\"']:(?P<module>[a-zA-Z0-9_-]+)[\"']\s*\)")
ANDROID_IMPORT = re.compile(r"^import\s+(android|androidx)\.", re.MULTILINE)


def dependencies_for(module: str) -> set[str]:
    build_file = ROOT / module / "build.gradle.kts"
    if not build_file.exists():
        return set()
    return {match.group("module") for match in PROJECT_REFERENCE.finditer(build_file.read_text(encoding="utf-8"))}


def main() -> int:
    missing_modules = [module for module in (*FORBIDDEN.keys(), "app") if not (ROOT / module / "build.gradle.kts").exists()]
    violations = [
        f":{source} must not depend on :{target}"
        for source, forbidden_targets in FORBIDDEN.items()
        for target in sorted(dependencies_for(source) & forbidden_targets)
    ]
    for module in ("domain", "application"):
        for source in (ROOT / module / "src").glob("**/*.kt"):
            if ANDROID_IMPORT.search(source.read_text(encoding="utf-8")):
                violations.append(f":{module} must not import Android APIs: {source.relative_to(ROOT)}")
    violations.extend(f"Required architecture module is missing: :{module}" for module in missing_modules)
    if violations:
        print("Architecture dependency violations:", file=sys.stderr)
        print("\n".join(violations), file=sys.stderr)
        return 1
    print("Architecture dependency direction verified.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
