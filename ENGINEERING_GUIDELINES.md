# 5 Core Engineering Principles (Engineering Guidelines)

## 1. Decoupled Core Logic
* **Principle:** Separate pure mathematical, state, and business logic from the UI layer and OS-specific APIs.
* **Benefit:** Keeps the codebase readable, portable across platforms or UI redesigns, and fast to verify via automated tests without booting an emulator or physical device.

## 2. Evidence-Based Debugging & Tiered Testing
* **Principle:** Never guess the root cause of system-level failures; always instrument telemetry or logging to gather empirical data before applying fixes.
* **Tiered Verification:** Use unit tests on CI to lock down mathematical logic and edge cases, while reserving on-device integration testing for hardware interactions, system permissions, and real-world frame pacing.

## 3. Atomic & Verified Changes
* **Definition of "Atomic":** An atomic change is defined by a **single, consistent, and reviewable intent**—not a rigid cap on the number of modified files. A multi-file commit spanning logic, UI, configuration, and tests remains atomic if all changes are required to complete one cohesive goal and can be reviewed as a single unit.
* **Revert & History Hygiene:** Keeping unrelated goals out of the same commit makes `git diff` clear and makes `git revert` safer and more predictable. However, because subsequent commits may depend on reverted code, always re-run appropriate tests after reverting. Avoid force-pushing (`--force`) to main branches unless strictly necessary.

## 4. Secure CI/CD & Release Continuity
* **Secret Management:** Never commit signing keystores (`*.jks`, `*.keystore`), API keys, or credentials to source control. Store secrets in the CI secret manager (e.g., GitHub Secrets) and maintain secure offline backups.
* **In-Place Update Continuity:** Maintain consistent package/bundle identifiers, signing certificates, and monotonically increasing version codes across builds to support seamless in-place updates.

## 5. Performance & Resource Hygiene
* **Hot-Path Optimization:** Avoid object allocations inside high-frequency frame loops (such as `onDraw` or game loops), and validate actual frame rates and memory usage with profiling tools on physical hardware rather than relying on assumptions.
* **Resource Separation:** Externalize strings, dimensions, and color palettes into dedicated resource files so localization and brand identity can evolve independently of core logic.