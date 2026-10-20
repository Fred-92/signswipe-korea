# ADR 0001: Phase 1 Android build foundation

## Status

Accepted - 2026-10-21

## Decision

- Use Android Gradle Plugin 9.0.1 with its built-in Kotlin support.
- Compile and target Android API 36, support API 26 and newer, and use Java 17 bytecode.
- Build the native UI with Jetpack Compose and manage Compose libraries through the BOM.
- Keep only the `:app` module in Phase 1. The hexagonal modules and Hilt composition root are created in Phase 2 so the phase boundary remains explicit.
- Use debug signing only for local and CI builds. Release signing is enabled only when all four non-blank `SIGNING_*` environment variables are present; partial configuration fails fast and signing files are never committed.
- Lock all dependency configurations and run lint, detekt, unit tests, coverage, APK assembly, architecture checks, and an emulator cold-start smoke test in CI.

## Consequences

The repository is buildable and testable before product functionality is introduced. Phase 2 can add modules without changing the application toolchain or CI contract.
