# Task 4: Property-Based Testing

**Project:** The Halls of 7800  
**Course:** COSC 442 — Software Quality Assurance & Testing  
**GitHub Issue:** [A1 — Integrate jqwik property-based testing](https://github.com/NHutton02/HallsOf7800-FinalProject/issues/2)  
**Status:** Implemented and locally verified; GitHub Actions verification is pending.

## 1. Purpose

Task 4 investigates and applies an additional software quality assurance tool or technique.
This project selected property-based testing and integrated jqwik to exercise behavioral
invariants over generated inventory, dungeon, and run-record/replay inputs. The technique
supplements, rather than replaces, conventional example-based JUnit tests.

This report records the integration, application-specific properties, controlled shrinking
demonstration, the independently discovered C6 production defect, and local quality evidence.
The original quality measurements remain recorded in [BASELINE.md](BASELINE.md); the project
workflow and CI expectations remain in [WORKFLOW.md](WORKFLOW.md).

## 2. Research and Tool Selection

### Property-based testing

Conventional example-based tests select particular input values and assert their expected
outcomes. Property-based tests state a general relationship or invariant, generate many inputs
within a defined domain, and check that invariant for each generated case. A property still needs
careful test design: a broad set of inputs cannot compensate for an incorrect or overly weak
invariant.

The relevant jqwik concepts are:

- **Generated inputs:** Arbitraries supply parameter values, either through jqwik's standard
  generators and constraints or through project-specific providers. This project bounds
  quantities, depths, seeds, names, and action sequences to keep test cases valid and manageable.
- **Invariants:** Assertions express behaviors that should hold for all generated examples, such as
  stack quantity conservation, floor reachability, or equivalence between a recorded run and its
  replay.
- **Shrinking:** When a generated example falsifies a property, jqwik searches for a smaller
  failing example. A reduced counterexample can make the relevant boundary or cause easier to
  understand, but shrinking is a diagnostic aid and not proof that every input was explored.
- **Edge cases:** jqwik can mix configured edge-case values into generated runs. The reports record
  edge-case totals and cases tried; edge-case generation supplements the bounded generated sample.
- **Reproducibility:** A fixed property seed permits a reported sequence of generated cases to be
  replayed. Application tests also use deterministic game/run seeds where applicable. A fixed seed
  provides repeatability, not exhaustive exploration.

### Comparison with example-based testing

Example-based tests are often clearer for a specific reported scenario, exact expected messages,
or a single boundary. They make deliberate cases explicit and can be quick to diagnose. Property
tests complement them by sampling combinations and by finding counterexamples not anticipated by
the test author. The C6 trapdoor restriction has both forms of evidence: jqwik discovered the
violation across generated floors, and deterministic JUnit cases now pin the reported seeds and
eligible trapdoor examples.

### Tool choice and version

The project selected **jqwik 1.9.3**, an open-source Java property-testing library with generated
parameters, custom arbitraries, edge-case support, failure reporting, shrinking, and JUnit Platform
integration. It was added as a Maven test dependency and verified with the project's Java 17,
JUnit Jupiter 5.14.4, and Maven Surefire 3.5.6 setup. Version 1.9.3 was selected as a stable,
explicitly pinned release that could be resolved and exercised in this project; pinning it also
makes the test tool version reproducible. Compatibility is supported by the actual Maven test and
PIT executions recorded below, not inferred solely from release notes.

Advantages demonstrated here include deterministic reproduction, broad sampling of bounded input
combinations, and useful minimized counterexamples. Limitations include the need to choose valid
and representative domains, the possibility of missing rare inputs, runtime cost for expensive
generation/replay cases, and the fact that fixed seeds do not establish exhaustive correctness.
Properties can also repeat the implementation's assumptions unless their invariants and, where
practical, independent checks are reviewed carefully.

References:

- [jqwik User Guide 1.9.3](https://jqwik.net/docs/1.9.3/user-guide.html) — property methods,
  parameter generation, arbitrary customization, edge cases, shrinking, and Maven use.
- [jqwik 1.9.3 release notes](https://github.com/jqwik-team/jqwik/releases/tag/1.9.3).
- [JUnit 5 User Guide: Maven](https://junit.org/junit5/docs/current/user-guide/#running-tests-build-maven)
  and [Maven Surefire: JUnit Platform](https://maven.apache.org/surefire/maven-surefire-plugin/examples/junit-platform.html).
- Claessen and Hughes, [“QuickCheck: A Lightweight Tool for Random Testing of Haskell Programs”](https://doi.org/10.1145/351240.351266),
  ICFP 2000, an influential research paper on property-based/randomized testing.

## 3. Maven and Quality Workflow Integration

The `pom.xml` contains jqwik as a **test-scoped** dependency:

```xml
<dependency>
    <groupId>net.jqwik</groupId>
    <artifactId>jqwik</artifactId>
    <version>1.9.3</version>
    <scope>test</scope>
</dependency>
```

Jqwik properties are discovered through the JUnit Platform used by Maven Surefire. The successful
targeted and full Maven test runs show that jqwik and ordinary JUnit tests execute together in this
project.

During integration, a temporary `JqwikSmokeTest` checked integer addition with 100 generated
examples and fixed jqwik seed `7800`. It verified that the engine was discovered and executing
generated cases. The temporary smoke test was removed after application-specific properties
replaced it; it is not included in the final test count. The temporary `JqwikShrinkingDemoTest`
is also absent. The controlled shrinking experiment is documented in Section 5.

The root [.gitignore](../../.gitignore) excludes `.jqwik-database`, jqwik's local failure
reproduction database, so local generated failure state is not accidentally added to version
control.

The quality-tool executions completed locally with the jqwik properties present:

- JaCoCo generated coverage reports during `clean test`.
- PIT discovered jqwik property methods as JUnit Platform tests during mutation analysis.
- SpotBugs completed its production-code analysis.

The current [GitHub Actions workflow](../../.github/workflows/quality.yml) has not yet been run
against pushed Task 4/C6 changes. **GitHub Actions verification remains pending**; previous workflow
success in [WORKFLOW.md](WORKFLOW.md) documents Task 2 evidence, not CI verification of these
changes.

## 4. Implemented Application Properties

All ten application-specific jqwik properties use fixed jqwik seed `7800`. For each property, the
actual number of successful checks equaled its configured number of attempts:

| Test class | Properties | Attempts/checks |
|---|---:|---:|
| `InventoryPropertyTest` | 4 | 400 |
| `DungeonGenerationPropertyTest` | 3 | 35 |
| `ReplayPropertyTest` | 3 | 130 |
| **Total** | **10** | **565 successful checks** |

### Inventory — `InventoryPropertyTest`

Four properties use fresh inventories and items per attempt:

1. **`stackingConservesQuantity`** generates a stackable kind and two quantities in the inclusive
   range 1–1,000. It verifies successful insertion, no additional occupied slot for the merge,
   expected combined quantity, and preservation of the stack's kind.
2. **`matchingStackCanBeAddedAtFullCapacity`** generates a stackable kind, capacity 1–26, and two
   quantities in the range 1–1,000. It fills all other slots with valid non-stackable daggers, then
   verifies `canAdd()` and `add()` allow the matching stack, preserve capacity and unrelated item
   entries, and conserve stack quantity.
3. **`unsuccessfulInsertionPreservesInventoryState`** generates capacity 1–26 and candidate
   quantity 1–1,000, fills the inventory with non-stackable daggers, and verifies a nonmatching
   potion is rejected without changing contents, quantities, occupied slots, or candidate quantity.
4. **`removalAndSplittingConserveQuantity`** generates total quantity 1–1,000 and a valid removal
   quantity 1 through that total, avoiding rejected invalid cases. It verifies returned plus
   remaining quantity, item kind, and partial versus complete removal behavior.

Representative kinds are healing potions, energy bars, refactoring scrolls, darts, and requirements
pages. The properties target stack conservation and capacity behavior; they do not exhaustively
cover every item kind, all transfer operations, equipment, or shop transactions. Broader inventory
work remains planned under [B1 — Issue #3](https://github.com/NHutton02/HallsOf7800-FinalProject/issues/3).

### Procedural generation — `DungeonGenerationPropertyTest`

1. **`sameConfigurationProducesEquivalentFloorLayouts`** runs 10 attempts. It generates depths
   1–9, run seeds from -1,000,000 to 1,000,000, and either exit setting; independent fresh
   generators with equal inputs must produce equivalent dimensions, terrain, stair positions, and
   room metadata.
2. **`generatedFloorsSatisfyStructuralAndReachabilityRules`** runs 15 attempts over depths 1–9 and
   seeds from -1,000,000 to 1,000,000. A test-side breadth-first search independently checks exit
   reachability and accessibility of rooms other than vaults and hidden rooms. It also checks
   stairs and their terrain, closed outer boundaries, and a minimum 12% passable tile area; it does
   not rely solely on `FloorValidator`.
3. **`generatedObjectsSatisfyPlacementConstraints`** runs 10 attempts with bounded run seeds and
   generated depths 1–9. Each attempt also checks targeted depths 3, 6, and 9. Assertions cover
   monster terrain/uniqueness and boss roles, Warden placement, item-pile terrain, trap terrain and
   safe-radius/room rules, and the boss-floor and Sanctum-adjacent trapdoor restrictions.
   Ordinary monsters, bosses, and special residents are treated separately; unsupported global
   item/monster non-overlap is not assumed.

These are deterministic samples rather than an exhaustive proof of all seeds, configurations,
floor layouts, or object placements. The C6 discovery and correction are detailed in Section 6.
Additional generation testing remains planned under
[B5 — Issue #7](https://github.com/NHutton02/HallsOf7800-FinalProject/issues/7).

### Persistence and replay — `ReplayPropertyTest`

1. **`runRecordSerializationAndParsingPreserveValidInformation`** runs 100 attempts. It generates
   seeds from -1,000,000 to 1,000,000, project difficulty values, alphabetic player names 1–20
   characters long, and canonical action-token lists up to 20 entries. Parsing serialized records
   must preserve seed, difficulty, name, and ordered actions exactly.
2. **`fullRecordedGameplayReplaysToEquivalentState`** runs 15 attempts with bounded seeds,
   difficulties, player names, and short action lists of 1–8 canonical actions (`W`, `F`, or
   `M:WEST`). Commands are submitted through the game session and checked against the actual run
   record. A fresh replay must match a broad observable snapshot, including player state, inventory,
   effects, floor, monsters, traps, quests, statistics, and recorded actions.
3. **`replayingAnActionPrefixReproducesItsIntermediateState`** runs 15 attempts with valid
   generated prefix lengths from zero through the sequence length. It checks zero, selected, and
   full prefixes against snapshots aligned to actions actually recorded, including the exact
   recorded prefix and corresponding gameplay state.

Replay actions are intentionally short and valid for the generated Atrium sessions; they avoid
unrecorded direct state changes. These tests do not provide broad coverage of actual filesystem
save/continue cycles, long dungeon runs, all command types, or cross-version replay. Further work is
planned under [B4 — Issue #6](https://github.com/NHutton02/HallsOf7800-FinalProject/issues/6).

## 5. Controlled Shrinking Demonstration

The integration included an intentionally defective stack-merging demonstration isolated to a
temporary test. Its property expected a merge operation to preserve the sum of the two quantities.
The intentionally defective implementation capped the merged result at 100:

| Evidence | Value |
|---|---:|
| Original generated inputs | 108 and 249 |
| Original expected quantity | 357 |
| Original actual quantity | 100 |
| Attempts before failure | 2 |
| Shrinking steps | 3 |
| Shrunk inputs | 1 and 100 |
| Shrunk expected quantity | 101 |
| Shrunk actual quantity | 100 |
| jqwik seed | `7800` |

This was an intentionally introduced defect in an isolated demonstration test, not a production
defect. The demo demonstrated that jqwik could find a failing generated example and reduce it to a
smaller counterexample. The temporary demo test was not retained in the final suite.

## 6. Independently Discovered Production Defect C6

The property `generatedObjectsSatisfyPlacementConstraints` discovered trapdoors on floors that
`TrapPlacer` documents as forbidden. Both the original and jqwik-shrunk counterexamples were
reproduced before correction:

| Counterexample | Run seed | Depth | Trapdoor position |
|---|---:|---:|---|
| Original | 4 | 3 | `(49,25)` |
| Shrunk after 2 steps | 3 | 6 | `(33,31)` |

The confirmed root cause was in `TrapPlacer.tableFor()`: it excluded a trapdoor if a boss was on
the next floor (`bossFor(depth + 1)`) but did not check whether the current floor itself was a boss
floor. Thus the boss floors at depths 3 and 6 could receive trapdoors.

The smallest correction adds a current-floor boss check to trapdoor eligibility. It preserves both
existing restrictions: no trapdoor on the floor immediately before a boss (`bossFor(depth + 1)`)
and no trapdoor on depth 9, the floor above the depth-10 Sanctum. The existing weights and random
streams were not changed for eligible depths.

[TrapPlacerTest](../../src/test/java/edu/towson/cosc442/halls7800/gen/TrapPlacerTest.java) adds
11 parameterized JUnit cases: the two reported boss-floor seeds, zero trapdoor weight at depths
2, 3, 5, 6, 8, and 9, and seeded trapdoor placements on eligible depths 1, 4, and 7. Before the
production correction, the new regression cases failed on both reported seeds and the two
current-boss table weights. After correction all 11 cases passed; the generated placement property
also passed its 10 configured checks. The complete clean regression suite passed with 35 tests.

This C6 correction is distinct from [C2 — Issue #11](https://github.com/NHutton02/HallsOf7800-FinalProject/issues/11),
the separate guardian-bypass defect concerning a trapdoor transition while a guardian is alive.
C2 was not addressed by the C6 change.

The correction preserves deterministic behavior within the corrected version and leaves the
layout, monster, and loot streams unchanged. However, a saved record stores a seed and actions,
not a versioned dungeon snapshot. A record created by an earlier build may therefore replay with
different trap contents on affected boss floors; exact cross-version replay compatibility is not
guaranteed.

The independently discovered work is tracked separately as
[C6 — Prevent trapdoor generation on forbidden boss floors, Issue #17](https://github.com/NHutton02/HallsOf7800-FinalProject/issues/17).
Its implementation and local verification are complete; GitHub Actions verification remains
pending until the change is pushed and the workflow is run.

## 7. Quality Results

The original values below are from [BASELINE.md](BASELINE.md). Current values were verified from
the local Surefire, JaCoCo, PIT, and SpotBugs reports after removing the temporary smoke test.
They are local results; GitHub Actions verification for these changes is pending.

| Metric | Original baseline | Current local result |
|---|---:|---:|
| Tests | 14 | 35 |
| Test pass rate | 100% | 100% |
| JaCoCo instruction coverage | 30.48% | 37.85% |
| JaCoCo line coverage | 30.50% | 38.30% |
| JaCoCo branch coverage | 20.60% | 30.21% |
| JaCoCo method coverage | 36.64% | 48.20% |
| JaCoCo class coverage | 65.75% | 73.29% |
| PIT mutation coverage | 9% | 17% |
| PIT test strength | 40% | 61% |
| SpotBugs findings | 48 | 48 |

The final local suite completed with 35 tests, 0 failures, 0 errors, and 0 skipped tests.

Current targeted package coverage:

| Package | Instruction | Line | Branch |
|---|---:|---:|---:|
| `item` | 75.66% | 73.78% | 59.66% |
| `gen` | 82.34% | 85.31% | 83.01% |
| `persist` | 23.60% | 19.92% | 14.13% |

PIT's current project summary reports **5,199 generated mutations, 903 detected mutations,
17% mutation coverage, and 61% test strength**. The detailed per-mutator outcomes distinguish
**894 explicitly killed**, **583 survived**, **3,713 without coverage**, **8 timed out**, and
**1 run error**. The run error was reported as a child-process connection reset. The summary's
reported detected count is not presented as the same measure as the detailed explicitly-killed
count. PIT output lists the jqwik `generatedObjectsSatisfyPlacementConstraints` property among
the tests used for coverage/mutation analysis.

The current SpotBugs report contains **48 findings**:

| SpotBugs category | Findings |
|---|---:|
| Bad Practice | 24 |
| Malicious Code | 21 |
| Style | 3 |
| **Total** | **48** |

The unchanged total does not imply that individual findings are identical to the baseline.
SpotBugs classifications remain potential issues that require investigation, not automatically
confirmed defects.

## 8. Evaluation and Limitations

The generated-input tests demonstrated practical value: they exercised many bounded combinations
and discovered a real trapdoor placement violation with reproducible and shrinkable counterexamples.
The corrected defect now has both a broad placement invariant and focused deterministic regression
cases. Inventory conservation/capacity and record/replay equivalence properties add repeatable
checks beyond the original example tests.

Important limitations remain:

- Inputs and attempt counts are intentionally bounded; these checks do not prove behavior for all
  possible quantities, seeds, maps, runs, or command sequences.
- Replay properties use short, safe Atrium sequences, not broad end-to-end dungeon journeys or
  filesystem-based save/continue scenarios.
- Persistence remains relatively weakly covered: current package coverage is 23.60% instruction,
  19.92% line, and 14.13% branch. More comprehensive save, malformed-record, and restoration tests
  remain useful.
- Seeded generation is deterministic within a version, but records are not versioned snapshots;
  cross-version replay can change when generation rules change.
- PIT took approximately 3 minutes 13 seconds in the final local run and emitted mutation
  timeouts plus one child-process connection-reset run error. Treat these as limitations of that
  analysis run, not as ordinary test-suite failures.
- The unchanged SpotBugs total needs evidence-based triage rather than suppression or metric-driven
  cleanup.
- GitHub Actions has not yet verified the current branch changes.

Future work includes expanded inventory/item behavior under
[B1 — Issue #3](https://github.com/NHutton02/HallsOf7800-FinalProject/issues/3), persistence and
replay testing under [B4 — Issue #6](https://github.com/NHutton02/HallsOf7800-FinalProject/issues/6),
and broader procedural-generation testing under
[B5 — Issue #7](https://github.com/NHutton02/HallsOf7800-FinalProject/issues/7).

## 9. Reproduction Instructions

Run these commands from the repository root in Windows PowerShell:

```powershell
.\mvnw.cmd -B test "-Dtest=InventoryPropertyTest"
.\mvnw.cmd -B test "-Dtest=DungeonGenerationPropertyTest"
.\mvnw.cmd -B test "-Dtest=ReplayPropertyTest"
.\mvnw.cmd -B test "-Dtest=TrapPlacerTest"
.\mvnw.cmd -B clean test
.\mvnw.cmd -B test-compile org.pitest:pitest-maven:mutationCoverage
.\mvnw.cmd -B compile spotbugs:spotbugs
```

The property test classes set jqwik seed `7800` in each property. The temporary smoke and
shrinking-demonstration classes are intentionally not part of these commands or the final suite.

## 10. Supporting Evidence and References

Project documentation and planning:

- [Initial quality baseline](BASELINE.md)
- [Task 2 quality workflow](WORKFLOW.md)
- [Task 3 improvement plan](IMPROVEMENT_PLAN.md)
- [Project Maven configuration](../../pom.xml)
- [Quality GitHub Actions workflow](../../.github/workflows/quality.yml) — configured workflow;
  execution against these changes is pending.

Application tests and defect evidence:

- [Inventory properties](../../src/test/java/edu/towson/cosc442/halls7800/item/InventoryPropertyTest.java)
- [Dungeon-generation properties](../../src/test/java/edu/towson/cosc442/halls7800/gen/DungeonGenerationPropertyTest.java)
- [Persistence/replay properties](../../src/test/java/edu/towson/cosc442/halls7800/persist/ReplayPropertyTest.java)
- [C6 deterministic regression tests](../../src/test/java/edu/towson/cosc442/halls7800/gen/TrapPlacerTest.java)
- [C6 production correction](../../src/main/java/edu/towson/cosc442/halls7800/gen/TrapPlacer.java)
- [A1 GitHub Issue #2](https://github.com/NHutton02/HallsOf7800-FinalProject/issues/2)
- [C2 GitHub Issue #11](https://github.com/NHutton02/HallsOf7800-FinalProject/issues/11)
- [C6 GitHub Issue #17](https://github.com/NHutton02/HallsOf7800-FinalProject/issues/17)
- [B1 GitHub Issue #3](https://github.com/NHutton02/HallsOf7800-FinalProject/issues/3)
- [B4 GitHub Issue #6](https://github.com/NHutton02/HallsOf7800-FinalProject/issues/6)
- [B5 GitHub Issue #7](https://github.com/NHutton02/HallsOf7800-FinalProject/issues/7)

Existing repository screenshots are baseline evidence, not screenshots of Task 4 or C6 execution:

- [Baseline JaCoCo summary](baseline/jacoco-summary.png)
- [Baseline PIT summary](baseline/pit-summary.png)
- [Baseline SpotBugs summary](baseline/spotbugs-summary.png)

No separate Task 4/C6 screenshots are present in the repository. Local generated reports are
available under `target/site/jacoco/`, `target/pit-reports/`, and `target/spotbugsXml.xml` after
the corresponding commands run. These generated files are build outputs and are not committed
supporting screenshots. GitHub Actions verification remains pending until the changes are pushed
and the workflow results are available.
