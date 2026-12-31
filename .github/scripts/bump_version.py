"""Raise the app's version for Android and iOS. Run by .github/workflows/version-bump.yml.

Usage, from the repository root: bump_version.py <major|minor|patch|build> [prerelease label]

- major, minor and patch raise that part of the x.y.z core. build keeps the core.
- With a label (such as alpha) the version is <core>-<label><NN>, where NN is one past the highest
  existing tag for that core and label: 1.0.0-alpha03 becomes 1.0.0-alpha04.
- Without a label the version is the core alone, which finalizes a prerelease.
- versionCode always goes up by one, and the iOS build number is set to the same value.
- The tag is the version with a v in front, such as v1.0.0-alpha04. The version itself has no v.
"""
import os
import re
import subprocess
import sys

GRADLE_FILE = "androidApp/build.gradle.kts"
XCCONFIG_FILE = "iosApp/Configuration/Config.xcconfig"
BUMP_TYPES = ("major", "minor", "patch", "build")

VERSION_NAME = re.compile(r'^(\s*versionName = ")([^"]+)(")', re.M)
VERSION_CODE = re.compile(r"^(\s*versionCode = )(\d+)()", re.M)
MARKETING_VERSION = re.compile(r"^(MARKETING_VERSION=)(\S+)()", re.M)
PROJECT_VERSION = re.compile(r"^(CURRENT_PROJECT_VERSION=)(\d+)()", re.M)


def fail(message: str) -> None:
    sys.exit(f"::error::{message}")


def read(path: str) -> str:
    # newline="" keeps the file's own line endings, so a bump changes only the version lines.
    with open(path, encoding="utf-8", newline="") as file:
        return file.read()


def write(path: str, content: str) -> None:
    with open(path, "w", encoding="utf-8", newline="") as file:
        file.write(content)


def current(pattern: re.Pattern, content: str, name: str, path: str) -> str:
    matches = pattern.findall(content)
    if len(matches) != 1:
        fail(f"Expected one {name} line in {path}, found {len(matches)}.")
    return matches[0][1]


def replace(pattern: re.Pattern, content: str, value: str) -> str:
    return pattern.sub(lambda match: match[1] + value + match[3], content)


def git_tags() -> list[str]:
    return subprocess.run(["git", "tag", "-l"], capture_output=True, text=True, check=True).stdout.split()


def next_version(version_name: str, bump_type: str, label: str, tags: list[str]) -> tuple[str, str]:
    match = re.fullmatch(r"(\d+)\.(\d+)\.(\d+)(-[a-z]+\d+)?", version_name)
    if not match:
        fail(f"Cannot read versionName '{version_name}'. Expected a form such as 1.0.0 or 1.0.0-alpha03.")
    major, minor, patch = (int(part) for part in match.groups()[:3])

    if bump_type == "major":
        major, minor, patch = major + 1, 0, 0
    elif bump_type == "minor":
        minor, patch = minor + 1, 0
    elif bump_type == "patch":
        patch += 1
    core = f"{major}.{minor}.{patch}"
    if not label:
        return core, core

    # The first releases, up to 1.0.0-alpha03, were tagged without the v, and their numbers count too.
    released = (re.fullmatch(rf"v?{re.escape(core)}-{label}(\d+)", tag) for tag in tags)
    number = max((int(found[1]) for found in released if found), default=0) + 1
    return core, f"{core}-{label}{number:02d}"


def main() -> None:
    if len(sys.argv) not in (2, 3) or sys.argv[1] not in BUMP_TYPES:
        fail("Usage: bump_version.py <major|minor|patch|build> [prerelease label]")
    bump_type = sys.argv[1]
    label = sys.argv[2] if len(sys.argv) == 3 else ""
    if not re.fullmatch(r"[a-z]*", label):
        fail(f"Prerelease label '{label}' may contain only lowercase letters, such as alpha, beta or rc.")

    gradle = read(GRADLE_FILE)
    xcconfig = read(XCCONFIG_FILE)
    old_name = current(VERSION_NAME, gradle, "versionName", GRADLE_FILE)
    old_code = current(VERSION_CODE, gradle, "versionCode", GRADLE_FILE)
    current(MARKETING_VERSION, xcconfig, "MARKETING_VERSION", XCCONFIG_FILE)
    current(PROJECT_VERSION, xcconfig, "CURRENT_PROJECT_VERSION", XCCONFIG_FILE)

    tags = git_tags()
    core, new_name = next_version(old_name, bump_type, label, tags)
    new_code = str(int(old_code) + 1)
    new_tag = f"v{new_name}"
    if new_tag in tags or new_name in tags:
        fail(f"Version {new_name} is already tagged. Pick another bump type, or add a prerelease label.")

    write(GRADLE_FILE, replace(VERSION_CODE, replace(VERSION_NAME, gradle, new_name), new_code))
    # The App Store rejects a suffix, so iOS gets only the x.y.z core.
    write(XCCONFIG_FILE, replace(PROJECT_VERSION, replace(MARKETING_VERSION, xcconfig, core), new_code))
    print(f"{old_name} ({old_code}) -> {new_name} ({new_code})")

    github_output = os.environ.get("GITHUB_OUTPUT")
    if github_output:
        with open(github_output, "a", encoding="utf-8") as file:
            file.write(f"new_version={new_name}\nnew_tag={new_tag}\nnew_code={new_code}\n")


if __name__ == "__main__":
    main()
