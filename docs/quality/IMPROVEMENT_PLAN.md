# Task 3: Prioritize and Plan Quality Improvements

**Status:** Original planning phase complete; Task 4 and the C6 correction are locally implemented
and verified; GitHub Actions verification remains pending.

**Post-plan update:** C6 was independently discovered through Task 4 property testing and added
as a separate Issue #17 work item after the original 15-item backlog was established. The original
backlog identifiers and priorities remain unchanged.

## Purpose and scope

This document defines the original prioritized engineering backlog for the COSC 442 project. It is
based on the [initial quality baseline](BASELINE.md), the [Task 2 quality engineering workflow](WORKFLOW.md),
existing project documentation, source-code evidence, beta-user reports, existing automated tests,
and SpotBugs findings.

The original planning phase established the 15-item backlog and its acceptance criteria. The initial
quality baseline remains preserved for comparison. Subsequent implementation status and the additional
C6 work item are recorded separately below.

## Initial quality baseline

- 14 JUnit tests executed and passing; 100% pass rate
- JaCoCo instruction coverage: 30.48%
- JaCoCo line coverage: 30.50%
- JaCoCo branch coverage: 20.60%
- PIT mutation coverage: 9%
- PIT test strength: 40%
- SpotBugs: 48 findings
- Existing CI, JUnit, JaCoCo, PIT, and SpotBugs workflow is operational

The baseline demonstrates a successful build and reproducible workflow, but limited test depth and
mutation effectiveness. Existing tests cover only selected combat, effects, movement, doors, turn
scheduling, item use, dungeon generation, inventory, scores, replay, visibility, and pathfinding
behavior. Coverage is not itself a sufficient completion criterion.

## Evidence-based prioritization criteria

1. Core reliability: save/replay, turn scheduling, floor transitions, inventory, quests, and combat.
2. Strength of evidence: confirmed source observations, then experimentally reproduced defects.
3. Potential user impact and the ability to reproduce the behavior deterministically.
4. Existing coverage and mutation weakness in the affected package.
5. Manageable scope and incremental implementation.
6. Replay and existing-seed compatibility.
7. Meaningful assertions and regression protection rather than numerical coverage alone.

## Independent AI-assisted investigation findings

Source evidence identifies the following suspected or confirmed root causes:

- `GameSession.submit()` does not record actions taken while the player is stunned, although
  `endPlayerTurn()` still advances effects and scheduling. Stun/snare replay requires reproduction.
- `StairsCommand.execute()` checks `livingBoss()` but `Traps.trigger()` directly changes floors for
  trapdoors. This is a source inconsistency requiring an integration reproduction.
- `Shop.buy()` spends gold and removes stock before `Inventory.add()` is checked. This is confirmed
  source evidence of a non-transactional purchase.
- `QuestLog.countQuestItems()` counts matching stack objects instead of summing their quantities.
  The three-pages-in-one-stack report is consistent with a confirmed source defect.
- `CombatResolver.resolve()` decides whether to apply an on-hit effect using pre-absorption damage,
  even though the shield may absorb all damage. The poison report requires boundary reproduction.

Significant test gaps include inventory capacity and stacking, shop transactions, shield and
immunity boundaries, effect stacking, turn scheduling, malformed and partial records, floor
transitions, guardian state, procedural-generation invariants, quest quantities, and progression
thresholds.

## Reported defects and reproduction status

All five defects require experimental reproduction and deterministic regression verification before
implementation conclusions are made. Source-supported diagnoses are not automatically considered
confirmed runtime defects.

1. **Stunned/snared save restoration:** suspected replay corruption in `GameSession.submit()`,
   `TurnScheduler`, and `EffectManager`; reproduce with fixed seed and snare/stun sequence.
2. **Guardian bypass:** source inconsistency between `StairsCommand` and trapdoor floor change;
   reproduce on a living-boss fixed floor.
3. **Lost gold and stock:** confirmed source ordering in `Shop.buy()`; reproduce with full inventory
   and with/without a matching stack.
4. **Quest item quantities:** confirmed source counting of stack objects in
   `QuestLog.countQuestItems()`; reproduce with a single three-item stack.
5. **Poison after shield absorption:** suspected on-hit-order defect in `CombatResolver.resolve()`;
   reproduce exact, partial, and zero post-shield damage boundaries.

## Broader quality opportunities

- Inventory and item: merge/split, quantities, capacity, equipment, invalid removal, and transaction integrity.
- Combat and effects: hit/miss/critical/armor/immunity/shields and effect stacking, expiration,
  cancellation, wetness, and death.
- Game engine: command acceptance/rejection, recording behavior only after intended semantics are
  verified, tie-breaking, haste/slow, removal, rescheduling, and floor changes.
- Persistence/replay: temporary save directories, malformed records, partial replay, menu actions,
  and state snapshots beyond position and turn.
- Procedural generation: fixed-seed equivalence, reachability, bounds, staircase/fallback validity,
  and entity/terrain placement invariants.
- Quest/progression: quantity thresholds, completion, known scrolls, perks, achievements, scoring,
  and lifetime state.
- Static analysis/maintainability: investigate significant, evidence-supported findings; distinguish
  source observations, reproduced defects, and intentional patterns.

These work streams may proceed incrementally with defect resolution. Reciprocal dependencies are
related work, not full blocking dependencies.

## Selected additional SQA technique

**jqwik property-based testing** was introduced during Task 4 as the first post-Task-3
implementation phase. A1 established jqwik integration, application-specific properties, and a
controlled shrinking demonstration. Task 5 can expand property coverage across inventory,
generation, replay, combat, and quest invariants. Properties should use fixed or controlled seeds
and should not depend on discovering an application defect.

## Selected product feature and Easter egg

**Shrine Altars** is the selected product feature. Throwable Potions is outside the planned scope.

The Shrine Altars requirements, verified directly against `FEATURES.md`, are:

1. Altars on floors 1-9 start with three charges; Atrium and Sanctum altars are inert.
2. An unidentified weapon or armor reveals its upgrade level; an unidentified potion or scroll
   identifies its whole kind; the drop consumes one charge and reports the upgrade/cursed status.
3. A known-cursed weapon or armor is cleansed to upgrade level +0 for two charges. Exactly one
   charge leaves it unchanged and consumes no charge.
4. An unidentified cursed item is identified on the first drop, with curse removal left for a later drop.
5. Identified non-cursed items, gold, quest items, and dormant altars perform a normal drop and use no charge.
6. Each altar maintains its own charge count across floor travel and save/continue.
7. Identified scroll kinds are known throughout the run, including Scribe Irani's quest progress.
8. Look mode reports remaining charges or dormancy. Existing seeds generate unchanged content, and
   records that never drop on a shrine replay exactly as before.

The JUnit Easter egg is an original project design decision, not a product-owner requirement. The
exact character name `JUnit` displays `Welcome, JUnit. May all your assertions pass.` It must not
alter RNG consumption, statistics, turns, inventory, or ordinary gameplay.

## Planning identifiers

- A1: jqwik property-based testing
- B1-B7: broader software quality testing, maintainability, and reliability improvements
- C1-C5: five reported beta-user defect investigations/fixes
- D1-D2: Shrine Altars and JUnit Easter egg

All original 15 planning items are linked to the actual GitHub Issues created for Task 3. C6 is
documented separately as a post-plan addition with its actual Issue reference.

## GitHub Issue references

| Planning identifier | GitHub Issue |
|---|---|
| A1 | #2 |
| B1 | #3 |
| B2 | #4 |
| B3 | #5 |
| B4 | #6 |
| B5 | #7 |
| B6 | #8 |
| B7 | #9 |
| C1 | #10 |
| C2 | #11 |
| C3 | #12 |
| C4 | #13 |
| C5 | #14 |
| D1 | #15 |
| D2 | #16 |

The following independently discovered Issue was added after the original 15-item backlog and
does not replace or renumber any original item:

| Additional identifier | GitHub Issue |
|---|---|
| C6 | [#17](https://github.com/NHutton02/HallsOf7800-FinalProject/issues/17) |

## 15-item engineering backlog

### A1 - Integrate jqwik property-based testing

**GitHub Issue:** #2

**Assignment task:** Task 4 - Investigate and Integrate a New Software Quality Assurance Tool or Technique

**Priority:** High.

**Problem:** The project lacks property-based testing even though inventory, procedural generation,
and replay behavior have stable invariants.

**Evidence:** 125 production source files, 14 initial tests, low mutation effectiveness, and core
seeded/deterministic systems.

**Affected areas:** `pom.xml` integration only in the implementation phase; test sources for
`Inventory`, `Item`, `DungeonGenerator`, `FloorValidator`, `ReplayRunner`, `RunRecord`,
`GameSession`, and `EffectManager`.

**Scope:** Establish jqwik, initial properties, shrinking demonstration, and repeatable Maven/CI
execution. Initial properties may cover inventory conservation, floor validity/determinism, and
replay equivalence. Task 5 expands properties.

**Acceptance:** jqwik executes in Maven/JUnit, a controlled failing example demonstrably shrinks,
at least initial inventory/generation/replay properties run repeatedly, and fixed seeds make results
reproducible.

**Verification:** Maven test lifecycle, targeted property tests, shrinking evidence, fixed-seed rerun,
and CI report preservation.

**Dependencies:** Best paired with B1, B4, and B5 fixtures; no dependency on discovering an application defect.

**Issue title:** `[A1] Integrate jqwik property-based testing`

**Labels:** `task-4`, `quality-tool`, `testing`, `enhancement`

---

### B1 - Expand inventory and item-management testing

**GitHub Issue:** #3

**Assignment task:** Task 5 - Improve Overall Software Quality

**Priority:** High.

**Problem:** Inventory behavior has one baseline stack-merging test and insufficient coverage of
capacity, splitting, item transfer, cursed equipment, and invalid removal.

**Evidence:** Item package branch coverage is 21%; existing tests lack shop, split, full-pack, and
matching-stack boundaries.

**Affected areas:** `Inventory`, `Item`, `EquippableItem`, `Shop`, `Identification`, and stackable item classes.

**Scope:** JUnit unit and parameterized tests for capacity, merge/split, quantity conservation,
invalid operations, cursed equipment, gold restrictions, and item transfer.

**Acceptance:** Every tested boundary asserts observable state or a meaningful return value.
Matching stacks merge even at capacity, full nonmatching capacity rejects, removal conserves
quantities, and targeted PIT mutations are detected.

**Verification:** JUnit parameterized tests, fixed fixtures, targeted PIT, and JaCoCo as supporting evidence.

**Dependencies:** Related incrementally to C3/C4 and jqwik A1.

**Issue title:** `[B1] Expand inventory and item-management testing`

**Labels:** `task-5`, `testing`, `inventory`, `high-priority`

---

### B2 - Expand combat and status-effect testing

**GitHub Issue:** #4

**Assignment task:** Task 5 - Improve Overall Software Quality

**Priority:** High.

**Problem:** Combat and effects have limited effective testing and low initial branch/mutation coverage.

**Evidence:** Combat initial branch coverage is 14% and mutation coverage is 18%.

**Affected areas:** `CombatResolver`, `Combat`, `EffectManager`, `Creature`, `AttackProfile`,
`StatusEffect`, and `AttackResult`.

**Scope:** Parameterized and integration tests for hit/miss/critical/armor, shield absorption,
immunity, effect stacking/cancellation/expiration, wet and burning conditions, and death.

**Acceptance:** Boundary tests assert damage, absorbed damage, HP, immunity, inflicted effect,
duration/magnitude, and defender state. No test depends only on method completion.

**Verification:** JUnit parameterized tests, scripted RNG, targeted PIT, and replay smoke tests.

**Dependencies:** Related incrementally to C5 and B4.

**Issue title:** `[B2] Expand combat and status-effect testing`

**Labels:** `task-5`, `testing`, `combat`, `high-priority`

---

### B3 - Strengthen game engine, command, and turn-scheduling testing

**GitHub Issue:** #5

**Assignment task:** Task 5 - Improve Overall Software Quality

**Priority:** High.

**Problem:** Central command and scheduler behavior is not broadly covered; replay and stun behavior
depend on it.

**Evidence:** Engine initial branch coverage is 16% and mutation coverage is 12%; existing tests cover
limited movement and item use.

**Affected areas:** `GameSession`, `TurnScheduler`, `CommandCodec`, command implementations,
trap/floor transitions, and actor scheduling.

**Scope:** Test acted/rejected commands, tie-breaking, delays, removals, rescheduling, haste/slow,
stun handling, and floor changes. Do not impose recording rules until intended behavior is verified.

**Acceptance:** Observable state and turn cost are asserted. Rejected commands do not perform
unintended state changes; deterministic scheduling and floor transitions are preserved.

**Verification:** JUnit unit/integration tests, fixed seeds, targeted PIT, and replay round trips.

**Dependencies:** Related incrementally to C1-C2 and B4.

**Issue title:** `[B3] Strengthen engine, command, and turn-scheduling testing`

**Labels:** `task-5`, `testing`, `engine`, `high-priority`

---

### B4 - Add persistence and deterministic replay testing

**GitHub Issue:** #6

**Assignment task:** Task 5 - Improve Overall Software Quality

**Priority:** Critical.

**Problem:** Persistence/replay is one of the lowest-covered critical systems and existing replay
coverage only exercises ordinary movement/search/wait.

**Evidence:** Persistence branch coverage is 14%; save/replay is also a reported defect surface.

**Affected areas:** `RunRecord`, `SaveStore`, `ReplayRunner`, `CommandCodec`, `GameSession`,
and `GameFactory`.

**Scope:** Temporary-directory save/load tests, full and partial replay, malformed records,
state snapshots, menu actions, and replay after every five defect/state-changing areas.

**Acceptance:** Fixed-seed original and replayed states match on HP, position, effects, inventory,
quests, monsters, floor state, turn count, and random-sensitive outcomes. Parsing failures are explicit.

**Verification:** JUnit integration tests, temporary directories, fixed seeds/scripted RNG,
PIT on parse/application branches, and full-suite regression.

**Dependencies:** Related incrementally to C1-C5 and B3.

**Issue title:** `[B4] Add persistence and deterministic replay testing`

**Labels:** `task-5`, `testing`, `persistence`, `critical`

---

### B5 - Add procedural-generation testing

**GitHub Issue:** #7

**Assignment task:** Task 5 - Improve Overall Software Quality

**Priority:** High.

**Problem:** One same-seed dungeon test does not cover structural validity or edge-case/fallback behavior.

**Evidence:** Initial generation mutation coverage is 5% and test strength is 11%.

**Affected areas:** `DungeonGenerator`, `FloorValidator`, `RoomPlacer`, `CorridorCarver`,
`RoomDecorator`, `ProceduralFloorSource`, `MonsterPopulator`, `LootPlacer`, and `TrapPlacer`.

**Scope:** Repeated-seed equivalence, reachability, bounds, stair/fallback validity, room roles,
placement invariants, and representative depth/seed combinations.

**Acceptance:** Fixed seeds reproduce maps and placements; entrance/exit paths are valid; entities
occupy valid terrain; fallback floors satisfy validators; shrine/altar generation is compatible with
existing seeds.

**Verification:** JUnit invariant tests, jqwik properties after A1, PIT, and replay seed tests.

**Dependencies:** A1 may expand properties; D1 requires seed and shrine invariants.

**Issue title:** `[B5] Add procedural-generation testing`

**Labels:** `task-5`, `testing`, `generation`, `high-priority`

---

### B6 - Add quest and progression testing

**GitHub Issue:** #8

**Assignment task:** Task 5 - Improve Overall Software Quality

**Priority:** High.

**Problem:** Quest/progression behavior has low initial mutation effectiveness and limited boundary coverage.

**Evidence:** Quest branch coverage is 7% and mutation coverage 1%; progression mutation coverage is
1% and test strength is 5%.

**Affected areas:** `QuestLog`, `Quest`, `Conversations`, `Shop`, `Experience`,
`AchievementTracker`, `Perk`, `ScoreCalculator`, and `LifetimeStats`.

**Scope:** Quantity/completion thresholds, known scrolls, perk boundaries, scoring, achievements,
and repeated/lifetime state.

**Acceptance:** Every threshold and completion transition has observable assertions; known scroll
progress and score arithmetic match rules; repeated runs do not duplicate or lose state.

**Verification:** JUnit parameterized/state tests, scripted RNG, PIT, and replay integration.

**Dependencies:** Related incrementally to C4 and D1 known-scroll behavior.

**Issue title:** `[B6] Add quest and progression testing`

**Labels:** `task-5`, `testing`, `quest`, `high-priority`

---

### B7 - Investigate static analysis, encapsulation, and maintainability findings

**GitHub Issue:** #9

**Assignment task:** Task 5 - Improve Overall Software Quality

**Priority:** Medium.

**Problem:** The baseline contains 48 potential static-analysis findings; not every finding represents
a defect or warrants a change.

**Evidence:** SpotBugs categories include exposed mutable state, mutable static layouts,
constructor exceptions, exception handling, and integer operations.

**Affected areas:** `FixedLayouts`, `GameSession`, `Creature`, `Player`, `Inventory`,
`FloorContents`, `CommandCodec.decode`, `RoomDecorator.paintPillars`, and significant findings
identified in the XML report.

**Scope:** Reproduce or prove reachability, classify source observations versus reproduced defects,
and change only significant evidence-supported risks. No suppressions or exclusions.

**Acceptance:** Every in-scope finding has source location, reachability/impact evidence,
classification, and disposition. Confirmed defects receive regression tests; intentional patterns
remain documented.

**Verification:** JUnit reproduction, SpotBugs rerun, targeted PIT, and alias/copy review.

**Dependencies:** Benefits from B1-B6 evidence; no broad architectural prerequisite.

**Issue title:** `[B7] Investigate static analysis and maintainability findings`

**Labels:** `task-5`, `static-analysis`, `maintainability`, `medium-priority`

---

### C1 - Fix replay corruption during stunned or snared turns

**GitHub Issue:** #10

**Assignment task:** Task 6 - Resolve Reported and Discovered Defects

**Priority:** Critical.

**Problem:** Stunned or snared turns may advance turn/effect state without the original action sequence
being represented correctly during save/continue or replay.

**Evidence:** `GameSession.submit()` has a stunned branch that bypasses normal command recording;
turns and effects continue in `endPlayerTurn()`. Source-supported suspicion; experimental reproduction required.

**Affected areas:** `GameSession.submit/endPlayerTurn`, `Traps.trigger`, `EffectManager.tick`,
`TurnScheduler`, `RunRecord`, `ReplayRunner`, and `CommandCodec`.

**Scope:** Reproduce with fixed seed/scripted RNG, determine intended stun/snare behavior, and fix
the smallest replay/turn-accounting inconsistency. Do not add recording behavior speculatively.

**Acceptance:** Original and replayed/continued state match for zero and multiple stun turns,
including HP, position, effects, monsters, floor, turn count, inventory, and randomness.
Save mid-stun using a temporary directory succeeds and restores deterministically.

**Verification:** Failing JUnit regression, fixed-seed replay, temporary save/continue round trip,
PIT around turn and effect branches.

**Dependencies:** Related incrementally with B3/B4.

**Issue title:** `[C1] Fix replay corruption during stunned or snared turns`

**Labels:** `task-6`, `bug`, `critical`, `save-replay`

---

### C2 - Prevent trapdoors from bypassing guardians

**GitHub Issue:** #11

**Assignment task:** Task 6 - Resolve Reported and Discovered Defects

**Priority:** High.

**Problem:** Trapdoors change floors directly, unlike stairs, which reject descent while a guardian is alive.

**Evidence:** Direct source inconsistency between `Traps.trigger()` and `StairsCommand.execute()`.
Experimental integration reproduction is required.

**Affected areas:** `Traps.trigger`, `StairsCommand.execute`, `GameSession.changeFloor/livingBoss`,
boss state, and floor transitions.

**Scope:** Reproduce alive/dead/deepest-floor cases and ensure every downward path uses the intended
guardian rule.

**Acceptance:** An alive guardian blocks trapdoor descent; a defeated guardian permits it; deepest-floor
and tutorial behavior remain correct; damage, replay, and floor state match expected behavior.

**Verification:** Fixed-floor JUnit integration tests, boss-state boundaries, replay round trip,
and PIT around guardian/transition conditions.

**Dependencies:** Related incrementally with B3/B4.

**Issue title:** `[C2] Prevent trapdoors from bypassing guardians`

**Labels:** `task-6`, `bug`, `guardian`, `high-priority`

---

### C3 - Make shop purchases atomic

**GitHub Issue:** #12

**Assignment task:** Task 6 - Resolve Reported and Discovered Defects

**Priority:** High.

**Problem:** `Shop.buy()` spends gold and removes stock before confirming that inventory can accept
the item.

**Evidence:** Confirmed source defect. Reproduce with full inventory and matching/nonmatching stacks.

**Affected areas:** `Shop.buy/buyPrice`, `Inventory.canAdd/add`, `Player.spendGold/addGold`,
`Identification.identify`, and `GameSession.buy`.

**Scope:** Validate affordability and capacity before mutations, while preserving matching-stack merge.

**Acceptance:** Failed purchases leave gold, stock, inventory, identification, and recording unchanged.
Successful purchases transfer exactly one item or merge correctly and deduct exact price.

**Verification:** JUnit parameterized full/partial/exact/matching capacity tests, replay test,
insufficient-gold test, and PIT.

**Dependencies:** Related incrementally with B1/B4.

**Issue title:** `[C3] Make shop purchases atomic`

**Labels:** `task-6`, `bug`, `inventory`, `high-priority`

---

### C4 - Count quest item quantities instead of stacks

**GitHub Issue:** #13

**Assignment task:** Task 6 - Resolve Reported and Discovered Defects

**Priority:** High.

**Problem:** Quest item counting counts matching stack objects instead of their quantities.

**Evidence:** Confirmed source defect in `QuestLog.countQuestItems()` plus stackable `QuestItem`
quantity behavior. Reproduce with a three-page stack.

**Affected areas:** `QuestLog.countQuestItems/update`, `Inventory`, `QuestItem`, Archivist quest logic,
and quest conversations.

**Scope:** Sum quantities for matching quest-item kinds while preserving unrelated quest behavior.

**Acceptance:** Totals 0-2 and 3+ produce correct progress/completion for one or multiple stacks;
pickup/drop/split and replay preserve the same totals.

**Verification:** Parameterized JUnit, inventory/quest integration, replay round trip, and PIT.

**Dependencies:** Related incrementally with B1/B6.

**Issue title:** `[C4] Count quest item quantities instead of stacks`

**Labels:** `task-6`, `bug`, `quest`, `high-priority`

---

### C5 - Prevent poison after complete shield absorption

**GitHub Issue:** #14

**Assignment task:** Task 6 - Resolve Reported and Discovered Defects

**Priority:** High.

**Problem:** An on-hit effect may be attempted based on pre-absorption damage even when a shield
absorbs everything.

**Evidence:** Source-supported hypothesis in `CombatResolver.resolve()`; requires exact, partial,
zero, armor, immunity, and stacking reproduction.

**Affected areas:** `CombatResolver`, `EffectManager`, `Creature`, `AttackProfile`, `StatusEffect`,
and `AttackResult`.

**Scope:** Reproduce boundary cases and base on-hit eligibility on damage that actually reaches the
defender while preserving armor, immunity, probability, and stacking rules.

**Acceptance:** Full absorption applies no poison or other on-hit effect; armor, zero damage,
immunity, partial absorption, and poison stacking behave correctly. Existing combat behavior remains
green.

**Verification:** Failing JUnit boundary/parameterized test, scripted RNG, effect-state assertions,
PIT, and replay smoke test.

**Dependencies:** Related incrementally with B2/B4.

**Issue title:** `[C5] Prevent poison after complete shield absorption`

**Labels:** `task-6`, `bug`, `combat`, `high-priority`

---

### D1 - Implement Shrine Altars

**GitHub Issue:** #15

**Assignment task:** Task 7 - Implement a Product Feature and Easter Egg

**Priority:** High.

**Problem:** Altars are decorative terrain rather than the charged identification/curse-cleansing
feature defined in `FEATURES.md`.

**Evidence:** Direct acceptance criteria in `FEATURES.md`; existing altar terrain and shrine room
placement plus drop, equipment, identification, examination, and quest systems.

**Affected areas:** `DropCommand`, altar charge state, `Floor`/`FloorContents`,
`EquippableItem`, `Identification`, `Examiner`, `QuestLog`, and replay/drop handling.

**Scope:** Implement all eight Shrine Altars criteria only. No Throwable Potions implementation.

**Acceptance:** Verified against all eight criteria listed above, including per-altar persistence,
known scroll progress, look-mode output, exact charge consumption, existing-seed stability, and
unchanged replay for runs that never use shrines.

**Verification:** Parameterized JUnit and integration tests, temporary save/continue/replay tests,
fixed-seed generation comparison, full suite, PIT, and SpotBugs.

**Dependencies:** Incremental with B1, B4, B5, and B6.

**Issue title:** `[D1] Implement Shrine Altars`

**Labels:** `task-7`, `feature`, `gameplay`, `high-priority`

---

### D2 - Implement JUnit character-name Easter egg

**GitHub Issue:** #16

**Assignment task:** Task 7 - Implement a Product Feature and Easter Egg

**Priority:** Medium.

**Problem:** The required original Easter egg is not yet implemented.

**Evidence:** Product requirements specify exact character-name triggering and welcome text.

**Affected areas:** New-game initialization and welcome-message path.

**Scope:** Exact name `JUnit` only. Add no gameplay, random, turn, inventory, or statistics behavior.

**Acceptance:** Exact name displays `Welcome, JUnit. May all your assertions pass.`; other names,
case variants, and ordinary spacing do not trigger it; RNG, turn count, stats, inventory, and ordinary
gameplay remain unchanged.

**Verification:** JUnit exact/non-trigger parameterized tests, RNG/turn/stat assertions, replay or
manual regression.

**Dependencies:** Incremental with B3/B4; independent of D1.

**Issue title:** `[D2] Implement JUnit character-name Easter egg`

**Labels:** `task-7`, `feature`, `easter-egg`, `medium-priority`

## Recommended implementation order

1. A1 jqwik integration and a controlled shrinking example.
2. B3/B4 engine and replay foundations, together where practical.
3. C1-C5 defect reproduction and fixes, with B1-B2/B6 regression work proceeding incrementally.
4. B1/B2/B6 test expansion.
5. B5 generation/property expansion.
6. B7 significant static-analysis/encapsulation investigation.
7. D1 Shrine Altars.
8. D2 JUnit Easter egg.
9. Task 8 reassessment and Task 9 reporting.

There is no requirement for all testing work to finish before defect resolution. Reciprocal
dependencies are handled incrementally as shared regressions and fixtures mature.

## Nonbinding proposed quality targets

These are planning goals, not mandatory gates:

- Maintain a 100% automated test pass rate.
- Instruction coverage: 50-60%.
- Line coverage: 50-60%.
- Branch coverage: 35-45%.
- PIT mutation coverage: 25-35%.
- PIT test strength: 60-75%.
- Meaningful, justified reduction of SpotBugs findings.
- Aim to resolve all five reported beta-user defects.
- Investigate and resolve significant independently discovered defects.

Meaningful assertions and defect/regression protection take priority over numerical targets.
Coverage or quality thresholds must not be weakened, and no static-analysis warning should be
excluded or suppressed merely to improve a report.

## Remaining risks and scope limitations

- Source-supported diagnoses are distinct from experimentally reproduced defect status.
- Save/replay semantics must be verified before adding or changing command-recording behavior.
- Static-analysis findings may be intentional or unreachable and require evidence before changes.
- Property tests must be controlled, repeatable, and appropriately shrinkable.
- Shrine Altars must not change existing seed/dungeon generation or unaffected replay sequences.
- UI/audio testability remains secondary to core gameplay reliability.
- All 15 GitHub Issue references are documented above and no Issue numbers are invented.

## Additional independently discovered work: C6

### C6 - Prevent trapdoor generation on forbidden boss floors

**GitHub Issue:** [#17](https://github.com/NHutton02/HallsOf7800-FinalProject/issues/17)

**Discovery:** The Task 4 `generatedObjectsSatisfyPlacementConstraints` property found a trapdoor
on a boss floor. The original counterexample was run seed 4, depth 3, position `(49,25)`; jqwik
shrunk it in two steps to run seed 3, depth 6, position `(33,31)`.

**Root cause:** `TrapPlacer.tableFor()` excluded a boss on the next floor but did not exclude a
boss on the current floor.

**Resolution and verification:** `TrapPlacer` now excludes trapdoors on current boss floors while
preserving the next-boss-floor exclusion and the depth-9 exclusion above the Sanctum. Eleven
parameterized regression cases cover both reported counterexamples, all restricted depths, and
seeded trapdoor placements on eligible depths 1, 4, and 7. The generation property and complete
local regression suite pass. PIT and SpotBugs have completed locally. GitHub Actions verification
remains pending until the changes are pushed and the workflow is run.

**Scope distinction:** C6 concerns trapdoor generation placement. It does not resolve C2, which
concerns a trapdoor bypassing a living guardian during play.
