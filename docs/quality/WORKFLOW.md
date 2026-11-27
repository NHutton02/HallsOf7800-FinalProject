
# Software Quality Engineering Workflow

**Project:** The Halls of 7800
**Course:** COSC 442 — Software Quality Assurance & Testing
**Assignment:** Task 2 — Establish the Quality Engineering Workflow

## 1. Purpose

The purpose of this workflow is to establish a repeatable, automated, and evidence-based engineering process for improving the quality of The Halls of 7800.

The workflow integrates GitHub Issues, AI-assisted development, automated testing, structural coverage analysis, mutation testing, static analysis, version control, and continuous integration.

The initial software quality assessment is documented in [BASELINE.md](BASELINE.md).

## 2. GitHub Issues Workflow

Significant engineering activities are organized and documented using GitHub Issues.

Issues are used to track:

- Reported beta-user defects.
- Independently discovered defects.
- Automated testing improvements.
- Maintainability and reliability improvements.
- Static analysis investigations.
- Continuous integration improvements.
- Product feature development.
- Documentation and other significant quality improvements.

Each significant Issue should include:

- A description of the problem or improvement opportunity.
- Supporting evidence.
- Impact and priority.
- Acceptance criteria.
- Planned verification procedures.
- Resolution and verification results.

Labels are used to categorize Issues by engineering activity and priority.

Issues remain open until their acceptance criteria have been appropriately verified.

## 3. Engineering Development Process

Significant engineering tasks follow the process below:

1. Identify a defect, risk, or quality improvement opportunity.
2. Create or select an associated GitHub Issue.
3. Inspect the relevant implementation and existing tests.
4. Determine the scope, risks, and acceptance criteria.
5. Develop an implementation and verification strategy.
6. Implement the proposed changes.
7. Add or update relevant automated tests.
8. Execute applicable quality verification activities.
9. Review the implementation and analysis results.
10. Commit and push verified changes.
11. Confirm successful continuous integration results.
12. Document the resolution and close the Issue.

When correcting defects, a failing regression test should be created before modifying production code whenever practical.

## 4. AI-Assisted Development

Persistent project-level instructions are established in the root-level [AGENTS.md](../../AGENTS.md) file.

These instructions define expectations for AI-assisted engineering, including:

- Understanding the assigned task before modifying files.
- Limiting implementation to the approved scope.
- Preserving existing application behavior.
- Maintaining deterministic gameplay and replay behavior.
- Developing meaningful and repeatable automated tests.
- Executing appropriate verification commands.
- Reporting actual test and quality analysis results.
- Documenting assumptions, limitations, and remaining risks.
- Avoiding unauthorized commits, pushes, merges, or Issue closures.

GitHub Copilot was directed to inspect AGENTS.md and the associated project documentation. Its response demonstrated an understanding of the project's engineering objectives, testing requirements, application-specific constraints, version control conventions, and completion criteria.

This verification established that Copilot could read and interpret the persistent instructions when explicitly directed to them. Continued human review is required to ensure compliance during subsequent engineering tasks.

The human developer remains responsible for reviewing, verifying, and accepting AI-generated changes.

## 5. Continuous Integration

The original GitHub Actions workflow only executed the Maven clean/test lifecycle, including the existing JUnit tests and JaCoCo coverage generation.

The improved workflow is defined in [.github/workflows/quality.yml](../../.github/workflows/quality.yml).

The workflow executes automatically on:

- Repository pushes.
- Pull requests.
- Manual workflow dispatch.

The workflow uses Ubuntu, Temurin Java 17, Maven Wrapper, and Maven dependency caching.

Repository permissions are limited to read access because the current workflow does not require write permissions.

### 5.1 JUnit and JaCoCo Job

This job compiles the application, executes the automated regression suite, and generates structural coverage reports.

Command:

```bash
./mvnw -B clean test
```

Generated artifacts:

- junit-reports
- jacoco-reports

The JUnit reports contain individual test results in XML and text formats.

The JaCoCo reports contain HTML, XML, and CSV coverage information.

### 5.2 PIT Mutation Testing Job

This job evaluates the effectiveness of the automated test suite by introducing mutations into the application and determining whether the tests detect them.

Command:

```bash
./mvnw -B test-compile org.pitest:pitest-maven:mutationCoverage
```

Generated artifact:

- pit-reports

The report contains project-level, package-level, and source-file-level mutation analysis.

A 45-minute job timeout is configured because mutation testing is more computationally expensive than standard regression testing.

### 5.3 SpotBugs Static Analysis Job

This job performs static analysis of the compiled application to identify potential software quality concerns.

Command:

```bash
./mvnw -B compile spotbugs:spotbugs
```

Generated artifact:

- spotbugs-reports

The artifact contains the generated SpotBugs XML analysis report.

Static analysis findings are treated as potential problems requiring engineering investigation rather than automatically confirmed defects.

### 5.4 Independent Job Execution

The three quality jobs execute independently.

This approach allows quality analyses to run in parallel and prevents a failure in one job from automatically preventing the other jobs from executing.

Each job provides an independently visible execution result and supporting analysis artifacts.

## 6. Quality Report Preservation

GitHub Actions preserves generated quality reports using the upload-artifact action.

| Artifact | Contents |
|---|---|
| junit-reports | JUnit XML and text reports |
| jacoco-reports | HTML, XML, and CSV structural coverage reports |
| pit-reports | HTML mutation analysis reports |
| spotbugs-reports | XML static analysis results |

Artifacts are retained for 30 days.

Artifact upload steps use an always condition to attempt to preserve available reports even when an earlier analysis step fails.

Missing expected reports cause the associated artifact upload step to fail.

Important project milestones and final quality evidence should also be preserved separately to avoid dependence on temporary artifact retention.

## 7. Quality Gate Policy

The initial quality gate policy distinguishes between successful verification and existing quality weaknesses.

| Quality Check | Policy |
|---|---|
| Compilation failure | Fail CI |
| Automated test failure | Fail CI |
| Quality analysis execution failure | Fail CI |
| Missing expected quality reports | Fail CI |
| JaCoCo coverage | Monitor and improve |
| PIT mutation coverage | Monitor and improve |
| PIT test strength | Monitor and improve |
| SpotBugs findings | Investigate and prioritize |

The initial application has approximately 30% instruction coverage, 9% mutation coverage, and 48 SpotBugs findings.

Immediately requiring high coverage thresholds or zero static analysis findings would prevent the inherited application from passing the workflow before meaningful improvements could be made.

Therefore, numerical quality metrics are initially monitored rather than enforced through arbitrary thresholds.

Future quality thresholds may be introduced when supported by measured improvements and appropriate engineering justification.

A successful workflow indicates that the configured verification activities completed successfully. It does not establish that the application is defect-free or sufficiently reliable for release.

## 8. Workflow Verification

The improved GitHub Actions workflow was executed successfully.

All three quality jobs completed, and all four expected artifacts were downloaded and inspected.

The JUnit XML reports confirm execution in a Linux environment using Eclipse Adoptium Java 17.0.21.1.

The results were compared with the initial software quality baseline collected locally.

### 8.1 Baseline Reproducibility

| Quality Metric | Task 1 Local Baseline | Task 2 CI Result |
|---|---:|---:|
| Automated Tests | 14 | 14 |
| Passing Tests | 14 | 14 |
| Test Failures | 0 | 0 |
| Test Errors | 0 | 0 |
| Skipped Tests | 0 | 0 |
| Instruction Coverage | 30.48% | 30.48% |
| Branch Coverage | 20.60% | 20.60% |
| Line Coverage | 30.50% | 30.50% |
| Method Coverage | 36.64% | 36.64% |
| Class Coverage | 65.75% | 65.75% |
| Complexity Coverage | 21.40% | 21.40% |
| PIT Line Coverage | 29% | 29% |
| Mutation Coverage | 9% | 9% |
| Test Strength | 40% | 40% |
| Generated Mutations | 5196 | 5196 |
| Detected Mutations | 442 | 442 |
| Uncovered Mutations | 4081 | 4081 |
| SpotBugs Findings | 48 | 48 |

The primary quality measurements are consistent between the local Windows environment and the GitHub Actions Linux environment.

These results demonstrate that the improved workflow produces reproducible quality evidence without introducing regressions detected by the existing automated tests.

### 8.2 Supplementary PIT Results

Inspection of the individual mutation reports provided the following additional measurements:

| Mutation Outcome | Count |
|---|---:|
| Killed | 434 |
| Timed Out | 8 |
| Survived | 673 |
| No Coverage | 4081 |
| Total | 5196 |

The detected mutation count includes 434 killed mutations and eight timed-out mutations.

The high number of uncovered and surviving mutations reinforces the need for broader and more effective automated testing.

### 8.3 Supplementary SpotBugs Results

Inspection of the SpotBugs XML report confirmed 48 findings.

| Finding Category | Count |
|---|---:|
| Bad Practice | 24 |
| Malicious Code Vulnerability | 21 |
| Dodgy Code | 3 |
| Total | 48 |

All 48 findings were classified as Priority 2, indicating normal confidence. Finding ranks ranged from 13 to 18.

These classifications do not establish the functional impact of each finding. Further investigation will be performed during subsequent quality improvement activities.

## 9. Version Control Practices

The repository uses meaningful commits to document the evolution of the software.

Significant changes should reference their associated GitHub Issues where practical.

Commits should remain appropriately scoped and should avoid unrelated changes.

Verification results should be documented before associated Issues are closed.

The original application and initial quality assessment are preserved through Git history and baseline documentation.

## 10. Definition of Done

An engineering task is considered complete when:

- Its acceptance criteria have been satisfied.
- Relevant implementation changes have been reviewed.
- Appropriate automated tests have been added or updated when required.
- Applicable regression tests pass.
- Required quality analyses have been executed.
- Significant warnings and remaining risks have been documented.
- Continuous integration verification has succeeded.
- Supporting evidence is available for review.
- The associated GitHub Issue documents the verified resolution.

Documentation-only and infrastructure changes may require different verification activities from production software changes.

## 11. Remaining Limitations and Future Improvements

The improved engineering workflow provides substantially more automated quality evidence than the original workflow.

However, several limitations remain:

- Numerical coverage and mutation thresholds are not yet enforced.
- Existing static analysis findings remain unresolved.
- Existing automated test coverage and mutation effectiveness remain limited.
- The additional software quality assurance tool has not yet been integrated.
- Graphical interface and audio testing remain limited.
- GitHub Actions artifacts expire after their configured retention period.
- Successful automated verification does not guarantee complete application correctness.

These limitations will guide future improvement activities.

## 12. Conclusion

The Halls of 7800 now has an established software quality engineering workflow integrating GitHub Issues, persistent AI-assisted development instructions, automated regression testing, structural coverage, mutation testing, static analysis, and quality report preservation.

The successful execution of the improved GitHub Actions workflow demonstrates that the quality analyses are operational and that the initial quality measurements are reproducible across local and CI environments.

The established workflow provides the foundation for prioritizing, implementing, documenting, and verifying meaningful software quality improvements throughout the remainder of the project.
