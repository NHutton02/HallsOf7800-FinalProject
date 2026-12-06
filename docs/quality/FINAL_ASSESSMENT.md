# Final Software Quality Assessment

## 1. Executive Summary

The inherited Halls of 7800 application built and passed its 14-test suite, but had low
structural and mutation coverage, limited regression protection for important gameplay systems,
48 SpotBugs findings, and five reported beta-user defects. The project responded with an
Issue-driven, regression-first program: expanded deterministic JUnit tests, jqwik properties,
targeted defect corrections, and selected maintainability changes.

At final implementation commit [`3942870`](https://github.com/NHutton02/HallsOf7800-FinalProject/commit/39428707a081ccfcdb43a575cb5669e63aa10c21),
the local reports record 176 passing Surefire tests, 51.12% instruction, 53.26% line, and 46.14%
branch coverage, 28% PIT mutation coverage, 65% test strength, and 44 SpotBugs findings. The
five reported defects and two independently confirmed defects were corrected with regression
evidence. The selected Shrine Altars feature and JUnit Easter egg were also implemented and
tested.

These results provide substantially stronger evidence of reliability and repeatability; they do
not prove the application defect-free. Mutation survivors, untested generation fallback behavior,
uncovered UI/audio code, and historical replay compatibility remain risks. The evidence supports
continued development and controlled beta testing, not a guarantee of unrestricted production
readiness.

## 2. Assessment Methodology

The comparison uses the original baseline recorded at commit
[`5292827`](https://github.com/NHutton02/HallsOf7800-FinalProject/commit/5292827) and final
implementation commit
[`39428707a081ccfcdb43a575cb5669e63aa10c21`](https://github.com/NHutton02/HallsOf7800-FinalProject/commit/39428707a081ccfcdb43a575cb5669e63aa10c21).
The final local Surefire, JaCoCo, PIT, and SpotBugs reports were generated from that final
implementation worktree; they were reused rather than rerunning expensive analyses for this
documentation task.

The local environment was Windows 11, Temurin Java 17.0.17, and Maven Wrapper 3.9.16. The project
uses JUnit 5.14.4, JaCoCo 0.8.12, PIT 1.30.1, and SpotBugs Maven Plugin 4.10.4.1. The comparable
verification sequence was:

```powershell
.\mvnw.cmd -B clean test
.\mvnw.cmd -B test-compile org.pitest:pitest-maven:mutationCoverage
.\mvnw.cmd -B compile spotbugs:spotbugs
```

Final Surefire reports total 176 tests, 0 failures, 0 errors, and 0 skipped. The 11 jqwik
`@Property` methods are counted as test methods by the test runner; their generated examples are
not additional Surefire tests.

**CI distinction:** GitHub Actions run
[#47705898386](https://github.com/NHutton02/HallsOf7800-FinalProject/actions/runs/47705898386)
completed successfully for final implementation commit
`39428707a081ccfcdb43a575cb5669e63aa10c21`. The JUnit and JaCoCo, PIT Mutation Testing, and
SpotBugs Static Analysis jobs all passed. The coverage and mutation measurements below remain
the results of the local reports described above; they are not presented as CI-measured metrics.

## 3. Initial and Final Quality Comparison

| Metric | Initial | Final | Absolute change |
|---|---:|---:|---:|
| Passing automated tests | 14 | 176 | +162 |
| Test pass rate | 100% | 100% | Maintained |
| JaCoCo instruction coverage | 30.48% | 51.12% | +20.64 percentage points |
| JaCoCo line coverage | 30.50% | 53.26% | +22.76 percentage points |
| JaCoCo branch coverage | 20.60% | 46.14% | +25.54 percentage points |
| PIT mutation coverage | 9% | 28% | +19 percentage points |
| PIT test strength | 40% | 65% | +25 percentage points |
| SpotBugs findings | 48 | 44 | −4 findings |

Coverage and mutation metrics use the project reports' displayed precision. PIT's initial
detailed outcome breakdown was not retained, so the baseline comparison is limited to the recorded
headline metrics.

The following package comparison focuses on gameplay and persistence areas that received
substantial testing. The initial baseline records instruction and branch coverage by package;
final line coverage is included for context, but no initial package-level line figures are
available for comparison.

| Package | Initial instruction | Final instruction | Change | Initial branch | Final branch | Change | Final line |
|---|---:|---:|---:|---:|---:|---:|---:|
| combat | 35% | 63.31% | +28.31 pp | 14% | 46.30% | +32.30 pp | 64.65% |
| effect | 60% | 80.94% | +20.94 pp | 38% | 71.93% | +33.93 pp | 81.82% |
| engine | 30% | 55.74% | +25.74 pp | 16% | 42.45% | +26.45 pp | 56.25% |
| entity | 41% | 63.49% | +22.49 pp | 8% | 34.91% | +26.91 pp | 57.12% |
| gen | 50% | 91.86% | +41.86 pp | 40% | 84.31% | +44.31 pp | 89.77% |
| item | 38% | 85.34% | +47.34 pp | 21% | 78.98% | +57.98 pp | 83.13% |
| persist | 23% | 65.76% | +42.76 pp | 14% | 48.91% | +34.91 pp | 66.95% |
| progression | 48% | 81.62% | +33.62 pp | 18% | 51.43% | +33.43 pp | 78.91% |
| quest | 21% | 64.27% | +43.27 pp | 7% | 45.86% | +38.86 pp | 58.33% |

The application entry-point and UI/audio packages still have no recorded automated coverage.
These improvements increase the amount and effectiveness of tested behavior; coverage does not
establish correctness for untested inputs or prove that remaining tested behavior is defect-free.

## 4. Broader Software Quality Improvements

The original prioritized backlog is documented in [IMPROVEMENT_PLAN.md](IMPROVEMENT_PLAN.md).
The completed work maps to its A1 and B1–B7 Issues:

- **B1 — Inventory and items, Issue #3:** Added meaningful inventory boundary, removal, equipment,
  transfer, and transaction tests. The shop-focused regression work also supported C3.
- **B2 — Combat and effects, Issue #4:** Expanded deterministic combat and status-effect coverage
  for damage, shields, immunity, effect timing, and death boundaries.
- **B3 — Engine and turn scheduling, Issue #5:** Strengthened command, scheduling, and engine
  behavior tests; related malformed-command findings are described under C7.
- **B4 — Persistence and replay, Issue #6:** Added save-store, run-record, replay, and state
  equivalence coverage, including temporary-directory persistence tests.
- **B5 — Procedural generation, Issue #7:** Added generation invariants and focused room-boundary,
  shrine-placement, and initialization evidence. A bounded search examined 576 combinations but
  did not naturally exercise the generation fallback; that behavior remains untested.
- **B6 — Quest and progression, Issue #8:** Added threshold, known-scroll translation, repeated
  identification, reward, and multi-run lifetime-stat persistence coverage.
- **B7 — Static analysis and maintainability, Issue #9:** Narrowed mutable layout exposure and
  improved explicit command validation. Four SpotBugs findings disappeared without suppressing
  findings or changing thresholds.

The associated implementation commits are linked in [Supporting Evidence](#11-supporting-evidence).
The work prioritized reproducible gameplay behavior and meaningful assertions over maximizing
coverage or eliminating every warning.

## 5. New SQA Technique

The project introduced jqwik 1.9.3 property-based testing under A1 (Issue #2). Eleven property
methods across inventory, dungeon generation, and replay exercise general invariants using bounded
generated inputs and fixed jqwik seed `7800`. The final test output records 565 successful
generated property checks. These checks are samples, not exhaustive proofs, and are distinct from
the 176 Surefire test count.

The properties cover quantity conservation and capacity, reproducible floor layouts and placement
constraints, run-record parsing/serialization, and deterministic replay equivalence. Generated
inputs make combinations beyond hand-picked examples practical; shrinking reduces a failing
generated case to a smaller counterexample, while fixed seeds make failures reproducible.

The generation property discovered C6 (Issue #17): a trapdoor could be generated on a boss floor.
It found run seed 4 at depth 3, then shrank to seed 3 at depth 6; focused deterministic tests
preserve the counterexamples. The production correction prevents trapdoors on the current boss
floor while retaining the other placement restrictions. Property testing supplements, rather
than replaces, explicit JUnit regression tests. Further detail is in
[PROPERTY_BASED_TESTING.md](PROPERTY_BASED_TESTING.md).

## 6. Defect Resolution

All five reported defects (C1–C5) were experimentally reproduced and regression-tested before
their corrections. Source inspection had supported the diagnoses, but reproduction and regression
results provide the stronger confirmation. C6 and C7 were independently discovered and corrected.

| Item | Problem, impact, and root cause | Correction and regression evidence |
|---|---|---|
| **C1 — Issue #10** | Stunned turns advanced turn/effect state without recording the attempted player action, so save/continue replay could diverge. | Preserved stunned player actions in the run record; replay and save/continue regressions verify equivalent state. Commit [`6de651a`](https://github.com/NHutton02/HallsOf7800-FinalProject/commit/6de651a). |
| **C2 — Issue #11** | A trapdoor could change floors while a guardian was alive; unlike stairs, trapdoor handling did not check the living-boss condition. | Applied the guardian restriction in trap handling. Fixed-floor tests cover living/defeated guardians, damage, lethal damage, deepest-floor limits, and unaffected transitions. Commit [`99f5f56`](https://github.com/NHutton02/HallsOf7800-FinalProject/commit/99f5f56). |
| **C3 — Issue #12** | A full-inventory shop purchase could deduct gold and remove stock before inventory insertion failed. | Made purchase validation precede transaction mutations while retaining matching-stack purchases. Tests assert failed-state preservation, successful price/stock transfer, and replay. Commit [`202ec19`](https://github.com/NHutton02/HallsOf7800-FinalProject/commit/202ec19). |
| **C4 — Issue #13** | Quest progress counted matching stack objects rather than the quantities within them. | Summed matching quest-item quantities; threshold, pickup/removal/split, completion, and reward regressions verify progress. Commit [`053f668`](https://github.com/NHutton02/HallsOf7800-FinalProject/commit/053f668). |
| **C5 — Issue #14** | Poison/on-hit eligibility used damage before shield absorption, allowing an effect after complete absorption. | Based effect eligibility on damage that reaches the defender. Scripted-RNG tests cover full, partial, and no absorption plus unaffected combat boundaries. Commit [`9135c49`](https://github.com/NHutton02/HallsOf7800-FinalProject/commit/9135c49). |
| **C6 — Issue #17** | Trap placement excluded a boss on the next floor but not on the current floor. | Added the current-floor boss restriction and deterministic counterexample regressions; the generated placement property also passes. Commit [`3a4153e`](https://github.com/NHutton02/HallsOf7800-FinalProject/commit/3a4153e). |
| **C7 — Issue #18** | Malformed staircase tokens could be decoded as an ascending command rather than rejected. | Added explicit validation for missing/invalid directions and regression cases while preserving valid command decoding. Commit [`0a925cf`](https://github.com/NHutton02/HallsOf7800-FinalProject/commit/0a925cf). |
| **C8 — Issue #19** | An initial shop-replay mismatch depended on an invalid test fixture rather than a confirmed production defect. | C8 was closed as not a confirmed production defect; it is not counted among the corrected defects. No production correction is attributed to it. |

The C8 issue is retained for traceability. Its closure records the investigation outcome, not a
production correction. The detailed original reports are in [BUGS.md](../../BUGS.md).

## 7. Feature and Easter Egg

**Shrine Altars (D1, Issue #15)** implements Option B in [FEATURES.md](../../FEATURES.md).
`ShrineAltarTest` covers the focused shrine rules; `ShrineAltarReplayTest` additionally exercises
procedural gameplay, save/load, and the production replay runner. The required criteria have
regression evidence:

| Acceptance criterion | Verification evidence |
|---|---|
| 1. Floors 1–9 start with three charges; Atrium and Sanctum are inert. | Shrine initialization and inert-floor tests. |
| 2. Dropped unidentified weapon/armor reveals upgrade and curse status; potion/scroll kinds are identified. | Item-kind identification tests and message assertions. |
| 3. Known cursed equipment is cleansed to +0 for two charges; one charge is insufficient. | Charge-boundary and equipment-state assertions. |
| 4. Unidentified cursed equipment must be identified on one drop and cleansed on a later drop. | Two-stage identification/cleansing regression. |
| 5. Identified non-cursed, unrelated, dormant, inert, and rejected drops preserve ordinary drop behavior and consume no charge. | Normal/rejected-drop and no-charge assertions. |
| 6. Each altar's charge count persists across floor travel and save/continue. | Independent altar-state, floor revisit, temporary save/load, and replay tests. |
| 7. Shrine scroll identification advances Lost in Translation. | Quest progress is asserted after shrine identification. |
| 8. Look mode reports charges/dormancy; existing generation and unaffected replay remain stable. | Examiner/look-mode tests and selected pre-feature comparisons. |

For compatibility evidence, selected generated floor hashes matched the pre-feature commit
`9135c49` for 12 combinations (seeds 0, 61, and 7800 at depths 1, 3, 6, and 9). A representative
16-action replay also matched. Shrine charge metadata was excluded from the comparison. These
selected same-version/pre-feature checks do not prove universal backward compatibility.

**JUnit Easter egg (D2, Issue #16)** displays exactly `Welcome, JUnit. May all your assertions
pass.` for the exact character name `JUnit`. Automated tests cover exact match, ordinary names,
case/spacing variants, and unchanged inventory, statistics, turn progression, and RNG consumption.
Manual spot-check: start a new game with the exact name `JUnit` and confirm the message; repeat
with `junit`, `JUnit `, and an ordinary name to confirm exact-match behavior. These are instructions
for manual verification, not a claim that a manual UI session was part of the recorded local
quality run.

## 8. Workflow and AI-Assisted Engineering

The project used `AGENTS.md`, the quality workflow, scoped GitHub Issues, regression-first defect
correction, and meaningful commits to make the work reviewable. The original 15-item backlog
(A1, B1–B7, C1–C5, D1–D2) retained its identifiers and task mappings; independently discovered
C6–C8 were tracked separately. All 19 GitHub Issues are closed, with zero open Issues; C8 was
closed as not a confirmed production defect. The [quality workflow](WORKFLOW.md) and
[GitHub Actions configuration](../../.github/workflows/quality.yml) provide automated build/test
and quality-analysis procedures.

AI-assisted contributions remain subject to human review and acceptance. The final local reports
and CI run are separate evidence: CI passed at final commit
`39428707a081ccfcdb43a575cb5669e63aa10c21`, while the reported quality metrics are from the
local reports.

## 9. Remaining Risks and Limitations

- **PIT:** The final report contains 5,259 total mutations. Its headline is 1,466 detected outcomes
  (28% mutation coverage; 65% test strength), but this includes timeout and memory-error outcomes.
  Exactly 1,442 mutants were explicitly killed; 789 survived; 3,004 had no coverage; 21 timed out;
  3 had memory errors; and 0 were run errors. The 1,466 headline must not be reported as 1,466
  explicitly killed mutants. Timeouts and memory errors are analysis limitations, not Surefire
  test failures.
- **Generation fallback:** A bounded investigation of 576 combinations did not reach the
  procedural fallback path. Its behavior remains unverified; generation was not redesigned solely
  to make that path testable.
- **Static analysis:** 44 SpotBugs findings remain: 24 constructor-throws findings, 18 mutable
  reference exposure findings, and two suspicious integer-operation findings. The final report
  identifies no remaining mutable-static-field or caught-`NullPointerException` findings. These
  warnings need case-by-case judgment and are not, by themselves, confirmed functional or security
  defects.
- **UI and audio:** Application/UI/audio code has little or no automated coverage, including 0%
  reported coverage for the entry-point and UI/audio packages. Manual presentation and audio
  regressions remain possible.
- **Compatibility:** Compatibility comparisons were selected, not universal. The game records
  seeds and commands rather than versioned world snapshots. Changes to replay recording,
  generation (including C6), or command interpretation can affect historical records in affected
  cases. Same-version deterministic replay and selected pre-feature comparisons do not guarantee
  every older save will reproduce identically.
- **CI:** The final implementation commit passed the listed GitHub Actions jobs. This confirms
  those CI executions, but does not replace or redefine the separately reported local quality
  measurements.

## 10. Final Recommendation

The application is suitable for continued development and controlled beta testing with the
current regression suite and known limitations communicated to testers. It should not be
represented as defect-free or as guaranteed ready for unrestricted production use.

Recommended next steps, in priority order:

1. Continue running and retaining the complete Actions workflow for future implementation
   changes, keeping CI job status distinct from locally measured quality metrics.
2. Triage PIT survivors and uncovered mutants in persistence, engine, and other high-impact
   gameplay paths; prioritize meaningful failure-detecting assertions over a numerical target.
3. Investigate the 44 remaining SpotBugs findings, starting with mutable-state exposure and
   suspicious arithmetic; correct only substantiated issues.
4. Find a non-intrusive way to verify procedural fallback behavior, or document why that path is
   unreachable under supported generation inputs.
5. Add isolated UI/audio regression checks for high-value user flows.
6. Define a replay compatibility/versioning policy before making further changes to generation or
   recorded command semantics.

## 11. Supporting Evidence

### Repository documentation

- [Persistent engineering instructions](../../AGENTS.md)
- [Initial quality baseline](BASELINE.md)
- [Quality improvement plan](IMPROVEMENT_PLAN.md)
- [Property-based testing report](PROPERTY_BASED_TESTING.md)
- [Quality workflow](WORKFLOW.md)
- [Reported defects](../../BUGS.md)
- [Feature requirements](../../FEATURES.md)
- [Project README](../../README.md)
- [How to play](../../HOW_TO_PLAY.md)
- [Maven configuration](../../pom.xml)
- [GitHub Actions quality workflow](../../.github/workflows/quality.yml)

### GitHub Issues

- A1: [#2](https://github.com/NHutton02/HallsOf7800-FinalProject/issues/2)
- B1–B7: [#3](https://github.com/NHutton02/HallsOf7800-FinalProject/issues/3),
  [#4](https://github.com/NHutton02/HallsOf7800-FinalProject/issues/4),
  [#5](https://github.com/NHutton02/HallsOf7800-FinalProject/issues/5),
  [#6](https://github.com/NHutton02/HallsOf7800-FinalProject/issues/6),
  [#7](https://github.com/NHutton02/HallsOf7800-FinalProject/issues/7),
  [#8](https://github.com/NHutton02/HallsOf7800-FinalProject/issues/8),
  [#9](https://github.com/NHutton02/HallsOf7800-FinalProject/issues/9)
- C1–C5: [#10](https://github.com/NHutton02/HallsOf7800-FinalProject/issues/10),
  [#11](https://github.com/NHutton02/HallsOf7800-FinalProject/issues/11),
  [#12](https://github.com/NHutton02/HallsOf7800-FinalProject/issues/12),
  [#13](https://github.com/NHutton02/HallsOf7800-FinalProject/issues/13),
  [#14](https://github.com/NHutton02/HallsOf7800-FinalProject/issues/14)
- D1–D2: [#15](https://github.com/NHutton02/HallsOf7800-FinalProject/issues/15),
  [#16](https://github.com/NHutton02/HallsOf7800-FinalProject/issues/16)
- Independent findings C6–C8: [#17](https://github.com/NHutton02/HallsOf7800-FinalProject/issues/17),
  [#18](https://github.com/NHutton02/HallsOf7800-FinalProject/issues/18),
  [#19](https://github.com/NHutton02/HallsOf7800-FinalProject/issues/19)

### Implementation commits

- Baseline: [`5292827`](https://github.com/NHutton02/HallsOf7800-FinalProject/commit/5292827)
- A1: [`63b7159`](https://github.com/NHutton02/HallsOf7800-FinalProject/commit/63b7159)
- B1/C3: [`202ec19`](https://github.com/NHutton02/HallsOf7800-FinalProject/commit/202ec19)
- B2/C5: [`9135c49`](https://github.com/NHutton02/HallsOf7800-FinalProject/commit/9135c49)
- B3/C7: [`c8958f9`](https://github.com/NHutton02/HallsOf7800-FinalProject/commit/c8958f9),
  [`0a925cf`](https://github.com/NHutton02/HallsOf7800-FinalProject/commit/0a925cf)
- B4/C1: [`6650ff2`](https://github.com/NHutton02/HallsOf7800-FinalProject/commit/6650ff2),
  [`6de651a`](https://github.com/NHutton02/HallsOf7800-FinalProject/commit/6de651a)
- B5/C6: [`1a4cf30`](https://github.com/NHutton02/HallsOf7800-FinalProject/commit/1a4cf30),
  [`3a4153e`](https://github.com/NHutton02/HallsOf7800-FinalProject/commit/3a4153e)
- B6/C4: [`053f668`](https://github.com/NHutton02/HallsOf7800-FinalProject/commit/053f668),
  [`09c3491`](https://github.com/NHutton02/HallsOf7800-FinalProject/commit/09c3491)
- B7: [`7e8d8f2`](https://github.com/NHutton02/HallsOf7800-FinalProject/commit/7e8d8f2)
- C2: [`99f5f56`](https://github.com/NHutton02/HallsOf7800-FinalProject/commit/99f5f56)
- D1/D2: [`23e1202`](https://github.com/NHutton02/HallsOf7800-FinalProject/commit/23e1202)
- Final D1 replay evidence and assessment checkpoint:
  [`3942870`](https://github.com/NHutton02/HallsOf7800-FinalProject/commit/39428707a081ccfcdb43a575cb5669e63aa10c21)

### GitHub Actions

- Successful workflow run [47705898386](https://github.com/NHutton02/HallsOf7800-FinalProject/actions/runs/47705898386)
  for final commit `39428707a081ccfcdb43a575cb5669e63aa10c21`; JUnit and JaCoCo, PIT Mutation
  Testing, and SpotBugs Static Analysis all passed.
- All 19 GitHub Issues are closed; zero remain open. C8 was closed as not a confirmed production
  defect.

