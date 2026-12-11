# Migration log

What broke in every step, why, and how it was fixed. The plan, the checklists and the step status are in
[MIGRATION-PLAN.md](MIGRATION-PLAN.md).

## Starting point (step 00)

| | Version |
| --- | --- |
| JDK (local and CI) | Temurin 11.0.33.1 |
| Gradle | 7.4 |
| Spring Boot | 2.6.3 |
| Netflix DGS | 4.9.21 |
| MyBatis Spring Boot Starter | 2.2.2 |
| jjwt | 0.11.2 |

- Tests: 68 passed, 0 skipped, on Temurin 11.0.33.1
- `spotlessCheck`: fixed in commit `2903d34`: `DefaultJwtServiceTest`, line too long since upstream commit `9d96868`
- `bootBuildImage`: N/A. The Spring Boot 2.6 plugin calls the Docker API 1.24
  (`Docker API call to 'localhost/v1.24/images/create?...' failed with status code 400`); the local Docker Engine
  <version> accepts API <MinAPIVersion from `docker version`> and newer. Checked again in every step; required from the first step in which the image
  builds.
- Gradle deprecation warnings (`./gradlew clean test spotlessCheck --warning-mode all`):
  - `:spotlessJava` uses the outputs of `:compileJava`, `:compileTestJava`, `:generateJava`, `:processResources` and
    `:test` without declaring a dependency (implicit dependency, deprecated, an error in Gradle 8.0). Cause: the
    Spotless `target project.fileTree(project.rootDir)` in `build.gradle` is rooted at the project directory, which
    contains `build/`. Execution optimizations are disabled for `:spotlessJava`. Has to be gone in step 06 (Gradle 8).
- Compiler warnings (`./gradlew clean compileJava compileTestJava -I migration/xlint.gradle`, i.e. `-Xlint:deprecation`
  and `-Xlint:unchecked`); test code has none:
  - `[deprecation]` `GraphQLCustomizeExceptionHandler.java:31` overrides `DataFetcherExceptionHandler.onException(...)`,
    deprecated in graphql-java 17 (17.3 comes with DGS 4.9.21); replacement: `handleException(...)` returning
    `CompletableFuture`. Has to be gone in step 03.
  - `[unchecked]` `GraphQLCustomizeExceptionHandler.java:110`: `add` on a raw `List` in `errorsToMap`. Not a
    deprecation; added to the Modernization backlog.
- Other observations:
  - `RealworldApplicationTests` runs without the `test` profile and creates `dev.db` in the project root.
  - The DGS codegen Gradle plugin adds `com.netflix.graphql.dgs.codegen:graphql-dgs-codegen-client-core` (5.0.6, the
    plugin's own version) to the `implementation` dependencies; it is not declared in `build.gradle`. A bump of the
    codegen plugin therefore also changes a runtime dependency of the application.
  - <...>

### Measuring method (runtime baseline)

Same for every step; see Baseline in [MIGRATION-PLAN.md](MIGRATION-PLAN.md).

- Machine: <CPU, RAM, OS>; nothing else running
- Build: `./gradlew clean bootJar`, then `dev.db` deleted before every start
- Start: `java -jar build/libs/<name>.jar` (not the `-plain` jar), 5 starts, median of
  "Started RealWorldApplication in … seconds"
- Heap after startup: `jcmd <pid> GC.heap_info`, a few seconds after the start
- Test time: `./gradlew clean test`, <one warm-up run, then the median of 3>
- Results: `migration/baseline/<step-id>/`

## Steps

<!--
Template of an entry. Copy it for every step; fill in the first part before any code change and the second part
when closing the step.

### Step <NN>: <scope>

Branch `migrate/<NN>-<name>`, started <YYYY-MM-DD>, closed <YYYY-MM-DD>, pull request <#n>, tag `step-<NN>-<name>`.

**Before the change**

- Goal: <what changes>
- Applies to this project (from the migration guide and release notes, each with a link and the place in the code):
  - <item> → <file or dependency>
- Expected: <what should break, what should stay the same>
- Risks: <...>

**After the change**

- What broke, root cause and fix, one item per problem:
  - **<symptom>**: <root cause, with a link>. Fix: <what was changed, commit>.
- API changes (golden files of the contract tests): <none, or what changed, why, approved on YYYY-MM-DD>
- Runtime baseline against the previous step: <no difference, or the accepted differences>
- Metrics: tests <n / skipped>, coverage <%>, test time <s>, startup <s>, heap <MB>, jar <MB>, image <MB or N/A>
- Debts (approved workarounds): <none, or what, why, and when it is removed>
- Where Claude's suggestions were wrong or incomplete: <...>
- Time spent: <h>
-->

## Accepted API changes

Every changed golden file of the contract tests, with the step, the reason and the date of the approval.

| Step | Golden file | Change | Reason |
| --- | --- | --- | --- |

## Debts

Approved workarounds that still have to be removed.

| Step | Workaround | Why | Removed in |
| --- | --- | --- | --- |

## Modernization backlog

Ideas collected during the migration steps, done on separate branches after step 10.

- Remove the generated default user: the startup log shows "Using generated security password" because
  `UserDetailsServiceAutoConfiguration` creates an in-memory user that the JWT authentication does not use.
- Type the map in `GraphQLCustomizeExceptionHandler.errorsToMap` (`Map<String, List<String>>`) instead of the raw `List`
  cast (compiler `[unchecked]` warning).
