# AI Agent Guidelines for TvSettings

Welcome to `packages/apps/TvSettings`. These guidelines establish software engineering standards, research practices, and mandatory test workflows for AI coding agents and external contributors working on this repository. This is in addition rather than a replacement to your global guidelines, you may have access to specific tools and code search resources not shared by all contributors.
---

## 1. General Engineering Principles

* **Strict DRY (Don't Repeat Yourself):** Avoid duplicate code blocks or copy-pasting logic across classes. Extract common behaviors into reusable helper functions or utility classes.
* **Modern Kotlin First:**
  * Write all **new** files in Kotlin.
  * Use idiomatic Kotlin constructs to keep code clean and readable (e.g., scope functions like `let`, `apply`, `also`; collection operators like `map` and `filter`; concise expression functions with `=`; and modern `when` statements).
* **No Magic Strings or Numbers:** Do not place literal numbers or hardcoded string values directly in business logic. Extract constants at the top of the file or reference Android XML resources (`@string/`, `@dimen/`).
* **Explicit Imports & Import Aliasing:** Always use explicit `import` statements at the top of the file rather than inline fully qualified class names. If there are naming conflicts or collisions between imported classes, use Kotlin's alias import syntax (e.g., `import com.android.tv.settings.Slice as SettingsSlice`).
* **Minimal & Focused Scoping:** Modify only code explicitly required to satisfy the bug fix or feature request. Do not make unrequested refactorings or style-only changes in untouched functions or files.

---

## 2. Codebase Research & Context Gathering

* **Inspect Git History for Rationale:** Before altering existing code, use `git log` and `git blame` on specific files/lines to understand past decisions and historical context:
  ```bash
  git log -p -n 5 <path/to/file>
  git blame -L <start>,<end> <path/to/file>
  ```
* **Cross-Repository Search via `cs.android.com`:**
  * **DO NOT** run global `grep` or file searches across the top-level AOSP root directory; the AOSP tree is too large.
  * To research framework APIs, system services, or shared libraries outside `packages/apps/TvSettings/`, use [Android Code Search (cs.android.com)](https://cs.android.com) or site specific tools that can do efficient global searches on Android repo.
  * Example query format: `https://cs.android.com/search?q=<symbol_or_class_name>`

---

## 3. Separation of Generic AOSP and Device-Specific Code

To maintain clean architecture and ensure platform stability, **generic AOSP code must contain only general capabilities and hooks**, while **all proprietary or vendor-specific UX MUST be implemented in Settings Slices or resource overlays**.

> [!WARNING]
> **Updatable Settings & Fork Stability:**
> The Updatable Settings architecture dynamically loads and updates settings pages at runtime. Any ad hoc modifications or proprietary logic hardcoded into private forks of `TvSettings` run a high risk of being overwritten, invalidated, or causing runtime crashes as slice provider is updated. Platform stability requires a strict separation: general infrastructure and UX hooks must be merged upstream into AOSP `TvSettings`, whereas proprietary and device-specific functionality must be isolated into Slices and Runtime Resource Overlays (`RRO`).

* **Vendor Extensions via Slices ([skills/SLICES.md](https://cs.android.com/android/platform/superproject/main/+/main:packages/apps/TvSettings/skills/SLICES.md)):**
  * Proprietary preferences, custom hardware controls, and vendor sub-screens must be implemented as Slices using the `com.android.tv.twopanelsettings.slices` framework. Refer to [skills/SLICES.md](https://cs.android.com/android/platform/superproject/main/+/main:packages/apps/TvSettings/skills/SLICES.md) for detailed implementation patterns, provider bases (`TvSettingsSliceProvider`), and caching requirements.
* **Resource Overlays ([overridable_strings.xml](https://cs.android.com/android/platform/superproject/main/+/main:packages/apps/TvSettings/Settings/res/values/overridable_strings.xml) & [config.xml](https://cs.android.com/android/platform/superproject/main/+/main:packages/apps/TvSettings/Settings/res/values/config.xml)):**
  * Never hardcode vendor-specific Slice URIs or configuration strings in Java/Kotlin classes. Place default or configurable Slice URIs in [overridable_strings.xml](https://cs.android.com/android/platform/superproject/main/+/main:packages/apps/TvSettings/Settings/res/values/overridable_strings.xml) (e.g., `main_fragment_slice_uri`, `network_fragment_slice_uri`, `display_sounds_fragment_slice_uri`) so OEMs can override them via resource overlays (`RRO`).
  * Feature toggles and optional settings preferences must use boolean flags in [config.xml](https://cs.android.com/android/platform/superproject/main/+/main:packages/apps/TvSettings/Settings/res/values/config.xml) (e.g., `config_show_regulatory_info`, `config_show_manual`, `config_additional_system_update_setting_enable`).
* **Intent Hook Patterns for Optional Vendor Activities:**
  * When launching optional OEM/vendor workflows from standard fragments, resolve intent actions dynamically through `PackageManager` rather than assuming vendor apps are present.
  * Example pattern in [NetworkFragment](https://cs.android.com/android/platform/superproject/main/+/main:packages/apps/TvSettings/Settings/src/com/android/tv/settings/connectivity/NetworkFragment.java): Optional intent hooks such as `com.android.tv.settings.HOOK_RESTRICT_WIFI_FOR_ERP` or `com.android.tv.settings.HOOK_UNCONNECTED_WIFI_CLICK` are queried via `ResolveInfo`. If a system package resolves the intent, the custom activity is launched; otherwise, `TvSettings` gracefully falls back to default AOSP behavior.

---

## 4. Direct-Openable Settings Fragments for AI Agents & AppFunctions (`@DirectOpenable`)

In two-panel `TvSettings`, `TvSettingsActivity` supports opening sub-pages directly using the Intent extra `:settings:show_fragment` (`TvSettingsActivity.EXTRA_SHOW_FRAGMENT`) and optional `:settings:show_fragment_args` (`TvSettingsActivity.EXTRA_SHOW_FRAGMENT_ARGUMENTS`).

To ensure safe navigation by AI agents, AppFunctions, and external system callers:
* **Annotate Safe Fragments with `@DirectOpenable`:** Any settings fragment that can be safely opened directly as an entry point and does not take parametric extras (i.e., self-contained preference subpages like `PowerAndEnergyFragment`, `AccessibilityShortcutFragment`, `NetworkFragment`, `FontScalePreferenceFragment`) **MUST** be annotated with `@com.android.tv.settings.util.DirectOpenable`.
* **Runtime Verification & Fallback:** `TvSettingsActivity` verifies at runtime that the requested fragment class exists and has `@DirectOpenable`. If a caller supplies an unannotated fragment class or an invalid class name:
  * `TvSettingsActivity` logs an error via `Log.e(TAG, "Unsupported activity / fragment name combo: activity=" + getClass().getName() + ", fragment=" + fragmentClassName)`.
  * It gracefully falls back to the default `createSettingsFragment()` without crashing.
* **Non-Direct-Openable Fragments:** Fragments that require parent state, session contexts, specific runtime parameters (like individual app details, account management flows, or setup wizards), or internal dialogs should **NOT** be annotated with `@DirectOpenable`.

---

## 5. Mandatory Test-Driven Development (TDD) Workflow

When fixing bugs or adding new settings capabilities, you **MUST** follow a strict Test-Driven Development workflow:

1. **Formulate Hypothesis:** Identify the root cause of the issue or missing functionality in the codebase.
2. **Write a Failing Test:** Create or update a unit test that asserts the expected behavior.
3. **Verify Failure:** Run the test and confirm that it fails for the exact reason hypothesized.
4. **Implement the Change:** Write the minimal code necessary to resolve the issue.
5. **Verify Pass:** Re-run the test to confirm it now passes.
6. **Run Full Test Suite:** Execute all `TvSettings` host tests to ensure no regressions were introduced.

---

## 6. Testing Workflows: Unit & On-Device Testing

### 6.1 Host Unit Tests (`atest`)

`TvSettings` uses Robolectric for host-side unit tests, which can be executed on host machines without requiring an attached physical device or running emulator.

* **Run all TvSettings unit tests:**
  ```bash
  atest TvSettingsRoboTests --host
  ```

* **Run a specific test class:**
  ```bash
  atest TvSettingsRoboTests:com.android.tv.settings.TvSettingsActivityTest --host
  ```

* **Run a specific test method:**
  ```bash
  atest TvSettingsRoboTests:com.android.tv.twopanelsettings.slices.EmbeddedSlicePreferenceTest#testSetUri_updatesHelper --host
  ```

> [!NOTE]
> External contributors working on AOSP can setup their environment with standard open-source lunch targets (e.g. `lunch aosp_tv_arm64-trunk_staging-userdebug` or `lunch sdk_car_x86_64-trunk_staging-userdebug`) before invoking `atest`.

### 6.2 On-Device & Emulator UI Testing ([skills/UIAUTOMATOR.md](https://cs.android.com/android/platform/superproject/main/+/main:packages/apps/TvSettings/skills/UIAUTOMATOR.md))

When requested by the user or when validating complex TV UI interactions (focus states, remote D-Pad navigation, slice layout rendering), test your changes on a physical TV device or emulator using **Android UI Automator**.

* **UI Automator Guide:** Refer to [skills/UIAUTOMATOR.md](https://cs.android.com/android/platform/superproject/main/+/main:packages/apps/TvSettings/skills/UIAUTOMATOR.md) for full commands on building `TvSettingsTwoPanelDebug`, intent launch actions, D-Pad key events (`input keyevent`), layout XML dumps (`uiautomator dump`), and screen captures (`screencap`).
* **Remote ADB Tunneling (`ssh -R`):** If the physical device or emulator is connected to a different host machine than your active build/agent environment, user can forward the ADB daemon port (5037) via SSH reverse port forwarding:
  ```bash
  ssh -R 5037:localhost:5037 <remote_host_with_device>
  ```
* **Proactive Task Completion Suggestion:** When concluding a task where on-device testing was not explicitly performed but sounds useful (easily reproducible bug / testable feature), mention the possibility of testing on a device or emulator via UI Automator ([skills/UIAUTOMATOR.md](https://cs.android.com/android/platform/superproject/main/+/main:packages/apps/TvSettings/skills/UIAUTOMATOR.md)) in your final summary message to the user.

---

## 7. Post-Execution Subagent Code Review Workflow

To prevent context overload and attention dilution in long-running agent sessions, perform a dedicated multi-perspective code review step once implementation and unit testing are complete.

### Step-by-Step Review Protocol

1. **Stage All Changes in Source Control:** Before starting the review, make sure all new and modified files are added to git tracking:
   ```bash
   git add .
   ```
2. **Partition Guidelines Across Subagents:**
   * Split the guidelines in this document into logical focus areas (e.g., **Subagent A:** Kotlin style, DRY, and explicit imports; **Subagent B:** TDD assertion validity and test coverage; **Subagent C:** AOSP vs device-specific slice separation).
   * Launch dedicated subagents (e.g. via `invoke_subagent`), feeding each subagent its assigned logical section of rules and asking it to review the output of `git diff`.
3. **Simulated Subagents (Fallback):** If your agent framework lacks built-in subagent tools, simulate subagents by executing additional instances of your coding agent CLI command in separate terminal invocations or background tasks.
4. **Synthesize & Address Review Comments:** Review and resolve any lint, style, or architectural flags raised by the subagents before final submission.

---

## 8. Git Commit & Submission Workflow

Follow these standards when committing changes and uploading them to source control:

### 1. Start a Repo Branch
Always create a topic branch using `repo start` before committing:
```bash
repo start <branch_name> .
```

### 2. Commit Message Structure
Commit messages should be clean, readable, and focused on high-level intent.

* **Title Line:** Write a short, intuitive title summarizing the change (50-72 characters max).
* **Body Paragraph:** Write a clean paragraph explaining the bug or feature request and the high-level approach used to address it.
* **Avoid File & Method Bullet Lists:** Do **NOT** include long bullet lists repeating modified file names or method edits. The `git diff` already details *what* was changed.
* **Use Code Comments for Complex Logic:** If implementation details are not obvious from the diff, document how the code works directly in **inline code comments** (describing how the new code operates, *not* what was deleted or changed).
* **Footer Metadata:** Always include `Bug:` and ` `Tested:` footers at the bottom of the commit message.

```
Summary title giving intuitive understanding of the change

High-level explanation of the bug or feature request, and the overall
approach taken to resolve it.

Bug: <bug_id> (or NONE)
Test: <explanation of how the change was tested, e.g. atest TvSettingsRoboTests --host>
```
