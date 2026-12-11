## Step

<!-- Step id and scope from MIGRATION-PLAN.md, e.g. "04: Spring Boot 2.7 → 3.0". Link to the MIGRATION.md entry. -->

## What changed and why

<!-- One line per group of changes, with a link to the migration guide or release notes where it is not obvious. -->

## Checklist

- [ ] `./gradlew clean test spotlessCheck` green locally and in CI, on the step's JDK
- [ ] Test count not lower than after the previous step; nothing skipped, disabled or deleted
- [ ] Contract tests pass without golden file changes, or every change is listed in `MIGRATION.md` and approved
- [ ] Quick runtime check done and compared with the previous step
- [ ] No new warnings in the startup log; no new compiler or Gradle deprecation warnings, or each one explained
- [ ] No workaround, or each one approved and logged as debt in `MIGRATION.md`
- [ ] Nothing unrelated to the step in the diff
- [ ] `MIGRATION.md` entry completed, `README.md` and the Status table in `MIGRATION-PLAN.md` updated

## Metrics

<!-- Quick check. Startup time, memory, test time and vulnerabilities: full measurement in steps 00, 10 and 11 only. -->

| | Previous step | This step |
| --- | --- | --- |
| Tests (passed / skipped) | | |
| Line coverage | | |
| Boot jar size | | |
| Container image size | | |
