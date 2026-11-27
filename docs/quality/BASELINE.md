
# Initial Software Quality Baseline — The Halls of 7800

**Course:** COSC 442 — Software Quality Assurance & Testing  
**Final Project:** Software Quality Improvement of an AI-Developed System  
**Assessment Date:** November 27, 2026  
**Application Version:** 1.0-SNAPSHOT (Original Starter Implementation)

## 1. Purpose and Scope

This assessment establishes the initial quality of The Halls of 7800 before significant software improvements are made. It provides a reference for prioritizing improvement opportunities, evaluating the effectiveness of subsequent changes, and comparing the initial and final systems in Task 8.

The assessment uses the existing automated test suite, JaCoCo structural coverage, PIT mutation testing, SpotBugs static analysis, source code inspection, beta-user reports, a manual application launch, and the initial GitHub Actions workflow.

Reported problems and static analysis findings are treated as potential defects until independently investigated and verified.

## 2. Development Environment and Quality Tools

| Component | Initial Environment |
|---|---|
| Development Environment | Visual Studio Code |
| Operating System | Windows |
| Terminal | PowerShell |
| Java Compilation Target | Java 17 |
| Build System | Maven Wrapper |
| User Interface | JavaFX 21.0.13 |
| JUnit | 5.14.4 |
| Maven Surefire | 3.5.6 |
| JaCoCo | 0.8.12 |
| PIT | 1.30.1 |
| PIT JUnit 5 Plugin | 1.2.2 |
| SpotBugs Maven Plugin | 4.10.4.1 |
| Continuous Integration | GitHub Actions |
| CI Environment | Ubuntu, Temurin Java 17 |

The original application was successfully built and launched locally. A public GitHub repository was established, and the initial GitHub Actions workflow completed successfully.

### Baseline Execution Commands

The following commands were used to establish the initial quality baseline:

```powershell
.\mvnw.cmd -B clean test
.\mvnw.cmd -B test-compile org.pitest:pitest-maven:mutationCoverage
.\mvnw.cmd -B compile spotbugs:spotbugs
.\mvnw.cmd spotbugs:gui
```

The original GitHub Actions workflow executes:

```bash
./mvnw -B clean test
```

Although JaCoCo coverage is generated during the test phase, the original CI workflow does not automatically execute PIT or SpotBugs, upload quality reports, or enforce explicit quality thresholds.

## 3. Initial Build and JUnit Test Results

| Metric | Initial Result |
|---|---:|
| Local Build | Success |
| Application Launch | Success |
| GitHub Actions Workflow | Success |
| Production Java Source Files | 125 |
| Test Java Source Files Including Helper | 13 |
| Test Classes | 12 |
| Tests Executed | 14 |
| Tests Passed | 14 |
| Failures | 0 |
| Errors | 0 |
| Skipped Tests | 0 |
| Test Pass Rate | 100% |

The initial Maven clean/test build completed successfully in 4.946 seconds.

The existing automated tests verify selected behaviors involving combat, status effects, movement, doors, turn scheduling, item usage, dungeon generation, inventory stacking, high scores, replay consistency, visibility, and pathfinding.

### Assessment

The successful build and passing test suite provide a positive starting point. However, the application contains 125 production Java source files and only 14 automated tests.

Although all existing tests pass, the limited size and scope of the test suite suggest that substantial portions of the application remain insufficiently tested. A 100% test pass rate does not establish that the application is free of defects or ready for release.

## 4. JaCoCo Structural Coverage

### Initial Coverage Results

| Metric | Covered | Missed | Total | Coverage |
|---|---:|---:|---:|---:|
| Instructions | 10,800 | 24,633 | 35,433 | 30.48% |
| Branches | 665 | 2,563 | 3,228 | 20.60% |
| Lines | 1,847 | 4,209 | 6,056 | 30.50% |
| Methods | 428 | 740 | 1,168 | 36.64% |
| Classes | 96 | 50 | 146 | 65.75% |
| Complexity | 616 | 2,263 | 2,879 | 21.40% |

Percentages were calculated using the counts provided by the original JaCoCo report. The report displays instruction coverage as 30% and branch coverage as 20%.

The reported class count includes compiled classes and therefore differs from the number of production Java source files.

Complexity coverage represents JaCoCo's covered cyclomatic complexity measurement and is not a direct measurement of software maintainability.

### Coverage by Package

| Package | Instruction Coverage | Branch Coverage |
|---|---:|---:|
| app | 0% | 0% |
| combat | 35% | 14% |
| effect | 60% | 38% |
| engine | 30% | 16% |
| entity | 41% | 8% |
| gen | 50% | 40% |
| item | 38% | 21% |
| persist | 23% | 14% |
| progression | 48% | 18% |
| quest | 21% | 7% |
| ui | 0% | 0% |
| ui.audio | 0% | 0% |
| util | 83% | 63% |
| world | 74% | 54% |

### Assessment

The initial JaCoCo results demonstrate that a significant portion of the application is not exercised by automated tests.

The overall instruction coverage of approximately 30% and branch coverage of approximately 21% indicate limited verification of application behavior and decision-making logic.

The following packages are particularly concerning because of their responsibilities within the application:

- `quest`: 7% branch coverage.
- `entity`: 8% branch coverage.
- `combat`: 14% branch coverage.
- `persist`: 14% branch coverage.
- `engine`: 16% branch coverage.
- `item`: 21% branch coverage.

These packages contain important gameplay functionality, including combat, player and monster behavior, quest completion, inventory management, and persistence.

The `world` and `util` packages have relatively stronger structural coverage.

The `ui`, `ui.audio`, and `app` packages have no recorded automated coverage. Although this represents a limitation, initial improvement efforts should prioritize core gameplay functionality because of its impact on application reliability and the feasibility of automated testing.

### Supporting Evidence

![Initial JaCoCo Coverage Report](baseline/jacoco-summary.png)

## 5. PIT Mutation Testing

### Initial Mutation Testing Results

| Metric | Initial Result |
|---|---:|
| PIT Version | 1.30.1 |
| Classes Included | 114 |
| Total Lines | 6,005 |
| Covered Lines | 1,749 |
| Line Coverage | 29% |
| Generated Mutations | 5,196 |
| Detected Mutations | 442 |
| Mutations Covered by Tests | 1,115 |
| Mutations Without Coverage | 4,081 |
| Covered but Undetected Mutations | 673 |
| Mutation Coverage | 9% |
| Test Strength | 40% |

The initial PIT execution encountered several timeout warnings and was manually interrupted. A subsequent execution produced the project coverage report used for this assessment.

The exact breakdown of killed, surviving, timed-out, and other mutation outcomes was not retained in the initial evidence. Therefore, these outcomes are not reported individually.

The 442 detected mutations should not be interpreted as exclusively mutations killed by failed test assertions.

### Mutation Testing Results by Package

| Package | Line Coverage | Mutation Coverage | Test Strength |
|---|---:|---:|---:|
| app | 0% | 0% | N/A |
| combat | 31% | 18% | 55% |
| effect | 59% | 30% | 57% |
| engine | 29% | 12% | 44% |
| entity | 30% | 6% | 33% |
| gen | 51% | 5% | 11% |
| item | 37% | 13% | 63% |
| persist | 20% | 19% | 88% |
| progression | 48% | 1% | 5% |
| quest | 17% | 1% | 6% |
| ui | 0% | 0% | N/A |
| ui.audio | 0% | 0% | N/A |
| util | 75% | 30% | 33% |
| world | 70% | 35% | 51% |

PIT displays 100% test strength for packages with zero covered mutations. These values are recorded as N/A because they do not provide meaningful evidence of test effectiveness.

### Assessment

The mutation testing results identify two significant weaknesses in the existing automated test suite.

First, approximately 78.5% of the generated mutations have no test coverage. This indicates that substantial portions of the application's behavior are not exercised by existing tests.

Second, approximately 60.4% of covered mutations are not detected. This suggests that many existing tests do not contain sufficiently effective assertions to identify incorrect behavior.

Several packages demonstrate significant differences between line coverage and mutation coverage:

- `progression`: 48% line coverage and 1% mutation coverage.
- `gen`: 51% line coverage and 5% mutation coverage.
- `quest`: 17% line coverage and 1% mutation coverage.
- `entity`: 30% line coverage and 6% mutation coverage.
- `engine`: 29% line coverage and 12% mutation coverage.

These results indicate that future testing efforts should focus not only on increasing structural coverage but also on improving test effectiveness through meaningful assertions, boundary-value testing, regression testing, and verification of expected outcomes.

PIT and JaCoCo use different analysis scopes and line-counting methods. Their respective line coverage measurements will therefore be maintained separately for future comparison.

### Supporting Evidence

![Initial PIT Mutation Testing Report](baseline/pit-summary.png)

## 6. SpotBugs Static Analysis

### Initial Static Analysis Results

SpotBugs identified 48 potential software quality problems in the original application.

| Category | Number of Findings |
|---|---:|
| Bad Practice | 24 |
| Malicious Code Vulnerability | 21 |
| Dodgy Code | 3 |
| Total | 48 |

### Breakdown of Findings

| Finding Type | Count |
|---|---:|
| Constructors Throwing Exceptions | 24 |
| Returning References to Mutable Objects | 12 |
| Storing References to Externally Mutable Objects | 6 |
| Mutable Static Fields | 3 |
| Integral Division Cast to Double or Float | 1 |
| Catching NullPointerException | 1 |
| Incorrect Oddness Check for Negative Numbers | 1 |
| Total | 48 |

### Significant Findings

#### Exposure of Mutable Objects

Several methods within `GameSession`, `Creature`, and `Player` expose references to mutable internal objects.

These findings represent potential encapsulation and maintainability concerns because other components may be able to modify internal application state.

However, some mutable references may be intentional within the existing architecture. Further investigation is required before determining whether changes are appropriate.

#### Mutable Static Fields

SpotBugs identified mutable static fields within `FixedLayouts`:

- `ATRIUM`
- `SANCTUM`
- `ORIENTATION`

These fields could allow unintended modification of shared dungeon layout information. Their usage and accessibility should be investigated.

#### Exception Handling

The `decode()` method in `CommandCodec` catches `NullPointerException`.

This finding warrants investigation to determine whether explicit input validation or more appropriate exception handling could improve reliability.

#### Questionable Integer Operations

SpotBugs identified an oddness check within `paintPillars()` that may behave incorrectly for negative numbers.

An integral division operation within a `draw()` method was also identified as potentially producing unintended numerical results.

Both findings require further investigation to determine whether they represent reachable functional defects.

#### Constructors Throwing Exceptions

SpotBugs identified 24 instances of constructors potentially throwing exceptions.

These findings should be evaluated individually because throwing an exception during construction may be appropriate when validating invalid input.

### Assessment

The 48 SpotBugs findings provide several opportunities to investigate application reliability, maintainability, encapsulation, and defensive programming.

However, static analysis findings do not automatically represent confirmed defects. Similarly, the SpotBugs category named "Malicious Code Vulnerability" does not establish that an exploitable security vulnerability exists.

The exact severity and priority distribution was not recorded in the initial evidence.

Future work should prioritize findings based on their actual impact rather than attempting to eliminate warnings solely to reduce the total number of findings.

### Supporting Evidence

![Initial SpotBugs Static Analysis Report](baseline/spotbugs-summary.png)

## 7. Reported Beta-User Defects

The provided `BUGS.md` file identifies five reported application defects.

Initial source code inspection identified potential explanations for these defects. However, reproduction and regression testing are required before confirming their root causes.

| Reported Defect | Potential Impact | Preliminary Priority |
|---|---|---|
| Shield Does Not Stop Poison | Incorrect combat behavior | High |
| Lost Gold When Purchasing Items | Loss of player resources and purchased items | High |
| Incorrect Quest Item Count | Prevents quest completion | High |
| Incorrect Save Restoration | Loss or corruption of game progress | Critical |
| Bypassing Guardians Through Trapdoors | Incorrect gameplay progression | High |

### 7.1 Shield Does Not Stop Poison

The player may receive a poison effect even when a shield completely absorbs an incoming attack.

Initial inspection of `CombatResolver` suggests that status effect application may depend on damage calculated before shield absorption.

This defect should be investigated using combat boundary-value and regression tests.

### 7.2 Lost Gold When Purchasing Items

Purchasing an item with a full inventory may result in the player losing gold without receiving the purchased item.

Initial inspection of `Shop` suggests that gold is deducted and the item is removed from shop inventory before confirming that the player's inventory can accept it.

This defect should be investigated using inventory capacity, transaction integrity, and regression tests.

### 7.3 Incorrect Quest Item Count

Multiple quest items contained within a single inventory stack may be counted as only one item.

Initial inspection of `QuestLog.countQuestItems()` suggests that the method counts matching inventory stacks instead of their total quantities.

This defect should be investigated using parameterized tests involving different item quantities and inventory configurations.

### 7.4 Incorrect Save Restoration

Continuing a saved game may restore incorrect player or monster state.

The application reconstructs saved games using the original seed and recorded player actions.

Initial inspection of `GameSession.submit()` suggests that actions attempted while the player is stunned may consume a turn without being recorded.

This could cause the restored game to diverge from the original gameplay sequence.

This defect is considered particularly significant because it may affect the reliability of the application's save and replay functionality.

### 7.5 Bypassing Guardians Through Trapdoors

Players may descend to another dungeon floor through a trapdoor without defeating the guardian responsible for preventing progression.

Initial inspection suggests that the normal staircase command performs a guardian check, while the trapdoor logic may change floors directly without enforcing the same restriction.

This defect should be investigated using state-based and integration tests involving floor transitions.

## 8. Initial Software Quality Assessment

### 8.1 Strengths

The original application demonstrates several positive characteristics:

- The application successfully builds and launches.
- All 14 existing automated tests pass.
- Maven Wrapper provides a repeatable build environment.
- GitHub Actions provides an initial automated testing workflow.
- JUnit, JaCoCo, PIT, and SpotBugs are already configured.
- Core gameplay logic is sufficiently separated from much of the graphical interface to support automated testing.
- Seeded random-number generation and existing testing utilities support deterministic testing.
- The world and utility packages have relatively stronger structural coverage.

### 8.2 Weaknesses

The initial assessment identifies several significant software quality weaknesses:

- The existing automated test suite is limited relative to the size and complexity of the application.
- Overall instruction, line, and branch coverage are low.
- Mutation coverage and test strength indicate insufficient test effectiveness.
- Several critical gameplay packages lack adequate regression protection.
- The graphical interface, audio, and application entry-point packages have no recorded automated coverage.
- SpotBugs identifies 48 potential static analysis concerns.
- Five beta-user defects have been reported.
- The initial CI workflow does not automatically execute mutation testing or static analysis.
- Quality report preservation and automated quality monitoring are limited.

## 9. Initial Risk Assessment and Improvement Opportunities

The following priorities are preliminary and are based on the available quantitative evidence, source code inspection, and reported beta-user problems.

| Risk or Improvement Opportunity | Supporting Evidence | Priority |
|---|---|---|
| Save and Replay Reliability | Reported defect; 14% persistence branch coverage | Critical |
| Quest Completion | Reported defect; 7% branch coverage and 1% mutation coverage | High |
| Inventory and Shop Transactions | Reported defect; 21% item branch coverage | High |
| Combat and Status Effects | Reported defect; 14% combat branch coverage | High |
| Player and Monster Behavior | 8% entity branch coverage and 6% mutation coverage | High |
| Game Engine Reliability | 16% branch coverage and 12% mutation coverage | High |
| Progression Test Effectiveness | 1% mutation coverage and 5% test strength | High |
| Dungeon Generation Test Effectiveness | 5% mutation coverage and 11% test strength | High |
| Continuous Integration Improvements | Limited automated quality checks | High |
| Mutable Application State | SpotBugs encapsulation findings | Medium-High |
| Exception Handling and Input Validation | SpotBugs findings | Medium-High |
| UI and Audio Testing | 0% automated coverage | Medium |

### Recommended Improvement Strategy

Based on the initial assessment, future quality improvement activities should focus on:

1. Establishing an improved quality engineering workflow that automatically executes relevant quality tools and preserves their reports.
2. Increasing automated test coverage of important gameplay components.
3. Improving test effectiveness through meaningful assertions, boundary-value testing, parameterized testing, regression testing, and mutation testing.
4. Investigating and resolving significant beta-user defects.
5. Independently identifying additional software quality problems through testing and static analysis.
6. Improving maintainability and reliability where supported by measurable evidence.
7. Investigating and integrating an additional software quality assurance tool or technique.
8. Verifying that new functionality does not negatively affect existing application behavior.

The initial priorities will be refined through GitHub Issues and further investigation during subsequent project tasks.

## 10. Consolidated Initial Quality Baseline

The following measurements will serve as the primary reference for the final software quality reassessment.

| Quality Metric | Initial Baseline | Final Result |
|---|---:|---|
| Application Build | Success | TBD |
| Application Launch | Success | TBD |
| GitHub Actions Workflow | Success | TBD |
| Automated Tests | 14 | TBD |
| Passing Tests | 14 | TBD |
| Test Failures | 0 | TBD |
| Test Errors | 0 | TBD |
| Test Pass Rate | 100% | TBD |
| JaCoCo Instruction Coverage | 30.48% | TBD |
| JaCoCo Line Coverage | 30.50% | TBD |
| JaCoCo Branch Coverage | 20.60% | TBD |
| JaCoCo Method Coverage | 36.64% | TBD |
| JaCoCo Class Coverage | 65.75% | TBD |
| JaCoCo Complexity Coverage | 21.40% | TBD |
| PIT Line Coverage | 29% | TBD |
| PIT Mutation Coverage | 9% | TBD |
| PIT Test Strength | 40% | TBD |
| Total Generated Mutations | 5,196 | TBD |
| Detected Mutations | 442 | TBD |
| Uncovered Mutations | 4,081 | TBD |
| SpotBugs Findings | 48 | TBD |
| Reported Beta-User Defects | 5 | TBD |

## 11. Assessment Limitations

The initial assessment provides quantitative and qualitative evidence of the application's current quality. However, several limitations must be acknowledged:

- Passing the existing automated tests does not establish complete functional correctness.
- The manual application launch does not represent comprehensive gameplay testing.
- The five reported beta-user defects have not yet been independently reproduced.
- SpotBugs findings have not all been investigated or confirmed as functional defects.
- Exact PIT mutation outcome categories were not retained.
- SpotBugs severity and priority distributions were not recorded.
- An additional software quality assurance tool has not yet been selected or evaluated.
- No comprehensive performance or graphical interface assessment has been performed.

These limitations will be considered when interpreting the baseline and evaluating subsequent improvements.

## 12. Final Reassessment Plan

After completing the planned software quality improvements, the application will be reassessed using the same or comparable testing and analysis tools.

The final assessment will compare:

- Automated test execution results.
- Structural code coverage.
- Mutation coverage and test strength.
- Static analysis findings.
- Resolution of reported and independently discovered defects.
- Broader reliability, maintainability, and testability improvements.
- Continuous integration effectiveness.
- Verification of newly implemented functionality.

Any significant changes to tool configuration, measurement scope, or analysis methodology will be documented to support a meaningful comparison.

The addition of new functionality may increase the number of source lines, branches, and generated mutations. These changes will be considered when interpreting the final quality measurements.

## 13. Conclusion

The Halls of 7800 is a functional beta-stage application with an established build environment and basic software testing infrastructure.

Although the application successfully builds, launches, and passes all existing automated tests, the initial assessment identifies substantial opportunities for software quality improvement.

The original automated test suite achieves approximately 30% instruction coverage, 21% branch coverage, 9% mutation coverage, and 40% test strength. SpotBugs identifies 48 potential software quality concerns, and five reported beta-user defects indicate weaknesses in important gameplay functionality.

Based on the available evidence, the application requires additional testing, defect investigation, automated quality monitoring, and reliability improvements before a higher level of confidence in its overall quality can be established.

Future project activities will prioritize meaningful, evidence-based improvements rather than attempting to maximize individual metrics without considering their significance.

This initial baseline will serve as the foundation for prioritizing engineering work and evaluating the final quality of the application.

## 14. Supporting Evidence

- [Initial JaCoCo Coverage Report](baseline/jacoco-summary.png)
- [Initial PIT Mutation Testing Report](baseline/pit-summary.png)
- [Initial SpotBugs Static Analysis Report](baseline/spotbugs-summary.png)
- Initial Maven and JUnit execution results.
- Initial successful GitHub Actions workflow.
- Original application source code and test suite.
- Original Maven configuration (`pom.xml`).
- Original GitHub Actions workflow (`.github/workflows/quality.yml`).
- Provided beta-user defect reports (`BUGS.md`).
- Provided product feature requests (`FEATURES.md`).
- Original starter application commit in Git history.
