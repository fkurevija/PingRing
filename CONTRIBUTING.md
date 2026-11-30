# Contributing to PingRing

Contributions are welcome. Here is how to get started.

## Prerequisites

- Android Studio (Ladybug+)
- JDK 17
- Android SDK 37
- A physical device running Android 10 (API 29) or higher

## Development Workflow

1. Fork this repository and clone your fork.
2. Create a feature branch from `master`:
   ```bash
   git checkout -b feature/your-feature
   ```
3. Make your changes.
4. Run the test suite:
   ```bash
   ./gradlew testDebugUnitTest
   ```
5. Run the linter:
   ```bash
   ./gradlew lintDebug
   ```
6. Build the debug APK:
   ```bash
   ./gradlew assembleDebug
   ```
7. Commit and push to your fork, then open a pull request against `master`.

## Commit Style

Use conventional commit prefixes where helpful:
- `fix:` — bug fixes
- `feat:` — new features
- `docs:` — documentation changes
- `refactor:` — code restructure without behavior change
- `test:` — adding or updating tests

## Review

All pull requests are reviewed and merged by the maintainer. CI runs `test jacocoVerify lintDebug` on every push; all checks must pass before merge.
