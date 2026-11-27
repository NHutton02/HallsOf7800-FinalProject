
# AGENTS.md

## 1. Project Overview

This repository contains The Halls of 7800, a Java-based dungeon adventure game being improved as part of the COSC 442 Software Quality Assurance and Testing final project.

The primary objective is to improve software reliability, maintainability, testability, and overall quality through evidence-based engineering practices.

The application uses Java 17, Maven, JavaFX, JUnit 5, JaCoCo, PIT, and SpotBugs.

## 2. Project References

Review the relevant project documentation before performing engineering work:

- README.md
- HOW_TO_PLAY.md
- BUGS.md
- FEATURES.md
- docs/quality/BASELINE.md
- pom.xml
- .github/workflows/quality.yml

The initial quality baseline must be preserved for comparison with the final implementation.

## 3. General Engineering Instructions

- Inspect relevant production code and existing tests before proposing changes.
- Understand the assigned task and its acceptance criteria before implementation.
- Limit changes to the requested scope.
- Preserve existing functionality unless a behavioral change is explicitly required.
- Prefer simple, readable, and maintainable solutions.
- Follow existing project conventions and architecture.
- Avoid unnecessary dependencies and unrelated refactoring.
- Do not modify generated files in target/.
- Do not fabricate test results, quality metrics, or verification evidence.
- Explain assumptions and report uncertainties.
- Do not make unrelated changes solely to improve numerical quality metrics.

## 4. Task Execution Process

For each assigned engineering task:

1. Review the associated requirements and GitHub Issue.
2. Inspect the relevant implementation and existing tests.
3. Identify the problem, affected components, and potential risks.
4. Propose an appropriately scoped implementation and verification strategy.
5. Implement the approved changes.
6. Add or update automated tests where appropriate.
7. Execute the required verification activities.
8. Review the resulting code changes and quality evidence.
9. Report the implementation results, limitations, and remaining risks.

Do not claim that a task is complete until its acceptance criteria have been verified.

## 5. Testing Requirements

Use JUnit 5 for automated testing.

Tests should:

- Verify observable behavior and meaningful expected outcomes.
- Include assertions that detect incorrect behavior.
- Cover normal, boundary, invalid, and exceptional inputs where appropriate.
- Use parameterized tests when multiple input combinations are relevant.
- Provide regression protection for corrected defects.
- Remain independent and repeatable.
- Avoid unnecessary dependencies on the graphical user interface.
- Avoid dependence on execution order.
- Use deterministic random seeds or existing scripted randomness utilities where appropriate.
- Use temporary directories for persistence tests rather than modifying actual player save files.

When correcting a defect, reproduce the incorrect behavior with a failing regression test before modifying production code whenever practical.

Do not weaken, remove, or disable existing tests simply to obtain passing results.

Do not create tests that execute code without meaningfully verifying behavior solely to increase coverage.

## 6. Application-Specific Requirements

The Halls of 7800 relies on interconnected gameplay systems and deterministic procedural generation.

Changes must consider their impact on:

- Player and monster state
- Combat and status effects
- Inventory and item quantities
- Quest progression
- Turn scheduling
- Dungeon generation
- Floor transitions
- Save and replay functionality

Preserve deterministic behavior for equivalent seeds, initial conditions, and player action sequences.

Avoid introducing uncontrolled randomness or dependencies on system time into core gameplay logic.

Maintain the separation between core gameplay logic and JavaFX interface code.

Changes affecting command execution, turn progression, or random-number generation must consider their impact on saved-game replay consistency.

## 7. Required Verification Commands

Run verification commands from the repository root.

### Windows PowerShell

Full automated test suite and JaCoCo coverage:

```powershell
.\mvnw.cmd -B clean test
```

Targeted test execution:

```powershell
.\mvnw.cmd -B test "-Dtest=ClassName"
```

PIT mutation testing:

```powershell
.\mvnw.cmd -B test-compile org.pitest:pitest-maven:mutationCoverage
```

SpotBugs static analysis:

```powershell
.\mvnw.cmd -B compile spotbugs:spotbugs
```

### Linux and GitHub Actions

```bash
./mvnw -B clean test
./mvnw -B test-compile org.pitest:pitest-maven:mutationCoverage
./mvnw -B compile spotbugs:spotbugs
```

Use targeted tests during development and execute the full regression suite before considering implementation work complete.

Run PIT and SpotBugs for significant production or test changes before final acceptance. If a required verification activity cannot be completed, explicitly report the reason.

For documentation-only changes, full mutation and static analysis runs are not required unless the task affects quality tooling or configuration.

Preserve required quality reports before running Maven clean again.

## 8. Quality Metrics and Analysis

The initial project baseline includes:

- 14 passing automated tests
- 30.48% JaCoCo instruction coverage
- 30.50% JaCoCo line coverage
- 20.60% JaCoCo branch coverage
- 9% PIT mutation coverage
- 40% PIT test strength
- 48 SpotBugs findings

Quality improvements should be guided by evidence and engineering significance rather than numerical targets alone.

Prioritize important gameplay behavior, regression protection, and meaningful assertions.

Investigate surviving mutations and uncovered code when determining where additional testing is valuable.

Treat static analysis findings as potential problems that require investigation.

Do not suppress static analysis findings, exclude production classes from analysis, or change quality thresholds solely to make metrics appear more favorable.

Any changes to analysis scope, tool configurations, or quality thresholds must be justified and documented.

## 9. GitHub Issues and Version Control

Significant engineering work should be associated with a GitHub Issue.

Issues should document:

- The problem or improvement opportunity
- Supporting evidence
- Impact and priority
- Acceptance criteria
- Verification results

Use meaningful, appropriately scoped commits.

Reference related GitHub Issues in commit messages where practical.

Do not automatically commit, push, merge, or close Issues without explicit user authorization.

Do not rewrite Git history or discard unrelated changes.

An Issue should only be closed after its acceptance criteria have been appropriately verified.

## 10. AI-Assisted Development Constraints

AI-assisted and agentic development is encouraged, but the human developer remains responsible for reviewing and accepting all changes.

When completing a task:

- Explain significant engineering decisions.
- Identify the files created or modified.
- Summarize the implemented changes.
- Report the exact verification commands executed.
- Report actual test and quality-analysis results.
- Identify any failures, warnings, or incomplete verification.
- Identify remaining risks and limitations.
- Avoid claiming successful verification when a command was not executed.

Ask for clarification when a requested change conflicts with established application behavior or project requirements.

Do not expand the implementation beyond the approved task without justification and user authorization.

## 11. Completion Criteria

An engineering task is considered complete when:

- Its requirements and acceptance criteria have been satisfied.
- Relevant automated tests have been added or updated.
- The required regression tests pass.
- Applicable quality analyses have been performed.
- Changes have been reviewed for correctness and maintainability.
- Significant findings and remaining risks have been documented.
- Supporting evidence is available for human review.

The final objective is meaningful, verifiable improvement to the overall quality of The Halls of 7800.
