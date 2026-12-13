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
- `spotlessCheck`: fixed in commit `f44c30d`: `DefaultJwtServiceTest`, line too long since upstream commit `9d96868`
- Full runtime measurement (`migration/baseline/step-00/`, commit `3da6ac4`): startup 4.35 s (JVM running for
  4.82 s), `./gradlew clean test` 21.5 s, live heap after startup 21.1 MiB, working set 185 MiB, boot jar 68.9 MiB,
  known vulnerabilities 21 Critical and 69 High (Trivy 0.77.0, database of 2026-12-11)
- `bootBuildImage`: N/A. The Spring Boot 2.6 plugin calls the Docker API 1.24
  (`Docker API call to 'localhost/v1.24/images/create?fromImage=docker.io%2Fpaketobuildpacks%2Fbuilder%3Abase'
  failed with status code 400 "Bad Request"`); the local Docker Engine 29.10.1 (Docker Desktop 4.102.0) accepts API
  1.40 and newer. Checked again in every step; required from the first step in which the image builds.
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

### Measuring method (runtime baseline)

Not changed after step 00. What is measured, and when (quick check at every step, full measurement in steps 00, 10
and 11): see Baseline → Runtime baseline in [MIGRATION-PLAN.md](MIGRATION-PLAN.md). The numbers come from a laptop and
are indicative.

- Machine: Intel Core i7-11800H (8 cores / 16 threads), 32 GB RAM, Windows 11 Home
- Conditions: on AC power, the same Windows power mode every time, run from a standalone Git Bash window; IDE,
  browser and Docker Desktop closed, no other Java processes (Gradle daemons stopped with `./gradlew --stop`, checked
  with `jps`). When the image size is measured, the image is built first and Docker Desktop closed before the
  measurement. In step 00, one run was about 25 % slower (startup 5.29 s instead of
  4.15–4.35 s), most likely because Docker Desktop or another Java process was running
- Build: `./gradlew clean bootJar` on the step's JDK, then `dev.db` deleted before every start
- Start: `java -jar build/libs/<name>.jar` (not the `-plain` jar), default JVM settings; one warm-up start, then the
  median of 3. Both numbers from the log line "Started RealWorldApplication in X seconds (JVM running for Y)"
  (Boot 3+: "process running for Y")
- Memory after startup: `jcmd <pid> GC.run`, then `jcmd <pid> GC.heap_info` (live heap); working set of the process;
  `jcmd <pid> VM.flags`
- Test time: `./gradlew clean test`, one warm-up run, then the median of 3
- Image size: `docker image ls`, with the builder used by `bootBuildImage`
- Known vulnerabilities: `trivy rootfs` on the boot jar, Critical and High counted; Trivy version and database
  date recorded
- Results of the full measurement: `migration/baseline/<step-id>/`

## Key decisions

One line per decision with its reason; extended during the steps.

- **The JDK and Spring Boot are never bumped in the same step.** Every failure then has one cause, and the diff of a
  step can be reviewed on its own.
- **The order of the steps follows the requirements of the target versions.** Java 17 before Boot 3 (its minimum),
  Boot 2.7 as a bridge (deprecations and `SecurityFilterChain` fixed on Boot 2), Boot 3.5 before 4.0 (the 4.0
  migration guide starts from 3.5), Java 25 last, on a Boot version that supports it.
- **Contract tests before the first version change, on the original stack.** The golden files record the API as it
  was, so every later API change shows up as a failing test and a diff of a golden file, not as a surprise for a
  client.
- **A golden file holds the status and the normalized body.** A changed status (e.g. 401 → 403) then shows up in the
  diff of the contract, not only in an assertion. Volatile values (token, dates, ids, cursors) are first checked
  against their format and only then replaced with placeholders, so a changed date format still fails a test.
- **Every contract test class runs on its own SQLite database file.** Results do not depend on the order of the
  tests; the cost, about 20–30 s more for `clean test` (one Spring context per class), is accepted.
- **Line coverage counts only the code the project maintains.** The types generated by DGS codegen
  (`io.spring.graphql.types`, about a third of all lines) are excluded from the JaCoCo report: their builders and
  `equals`/`toString` are not called by the application, and their code changes with every DGS version, so with them
  the coverage would change between steps without any change in the tests (step 01: 70.9 % with them, 91.2 % without).
- **OpenRewrite only for the mechanical part of single steps** (e.g. `javax` → `jakarta`), one recipe per commit and
  the result reviewed, run from an init script where possible so that `build.gradle` does not change. Not for the
  whole migration at once: every change has to stay reviewable and explainable.
- **Runtime measured in proportion:** a quick check at every step to catch regressions, a full measurement only at the
  start and the end (steps 00, 10, 11). Numbers from a laptop are indicative; there is no load test.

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
- Quick runtime check against the previous step: tests <n / skipped>, coverage <%>, jar <MB>, image <MB or N/A>;
  startup log <no new warnings, or which ones>; accepted differences: <none, or what and why>
- Debts (approved workarounds): <none, or what, why, and when it is removed>
- Where Claude's suggestions were wrong or incomplete: <...>
- Time spent: <h>
-->

### Step 01: contract tests (on Java 11 + Boot 2.6.3)

Branch `migrate/01-contract-tests`, started 2026-12-12, closed 2026-12-13, pull request #3, tag
`step-01-contract-tests`.

**Before the change**

- Goal: capture the REST and GraphQL contract as tests in `io.spring.contract` that run with every
  `./gradlew clean test`, before the first version change. No change in `src/main`; the only change in `build.gradle`
  is the `jacoco` plugin. Tests before the step: 68.
- Division of work: Claude writes the skeleton, the REST error and security tests and the GraphQL tests; the developer
  writes the REST happy paths, and records and reviews every golden file.
- Expected: about 55–65 new tests, two runs in a row with the same result, `git diff main -- src/main` empty.
- Risks: `created_at` has millisecond precision, so articles created in the same millisecond have no defined order in
  lists (test data is created a few milliseconds apart); the golden files record today's behaviour, bugs included
  (bugs go to the backlog, not fixed here). Gradle 7.4 uses JaCoCo 0.8.7, which does not support Java 21 or 25: its
  `toolVersion` has to be set in steps 06 and 09.

**After the change**

- Problems found (`src/main` unchanged; bugs went to the backlog):
  - **REST articles and comments carry an extra `"cursor": {"data": ...}` field.** `ArticleData` and `CommentData`
    implement the GraphQL `Node` interface, and Jackson serializes `getCursor()` in REST too. Recorded in the
    contract as it is today.
  - **Tests that passed once and failed in the next run.** REST comments and the feed have no `ORDER BY`, validation
    messages come from a `HashSet`, and the Windows clock ticks in about 15 ms. Fixed in the tests: REST comments
    sorted in the normalizer, one invalid field per test, a 20 ms wait between records whose order is asserted.
  - **GraphQL `Comment.article` fails with `ClassCastException`:** `CommentDatafetcher` puts a `HashMap` into the
    `localContext`, `ArticleDatafetcher.getCommentArticle` expects `CommentData`. A bug from before the migration.
- API changes: none (golden files recorded for the first time).
- Quick runtime check: tests 68 → 158 (83 contract tests: 50 REST, 33 GraphQL), 0 skipped; coverage without the
  generated DGS types: lines 91.2 %, instructions 74 %; jar 68.9 MiB (unchanged); startup log clean.
- Mutation check (local): a changed date format fails 17 REST tests on the format check; a renamed `errors` field
  fails the 7 validation tests; removing the `GET /articles/feed` security rule fails exactly one test (401 → 500).
- Debts: none.
- Where Claude was wrong: assumed REST comments and the feed are ordered; did not foresee the cursor in REST.
- Division of work: as planned, except that Claude also wrote the REST list tests, handed over to save time.
- Time spent: about 12 h.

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
- Stop leaking the GraphQL cursor into REST: `ArticleData` and `CommentData` implement `Node` for GraphQL paging, and
  Jackson serializes `getCursor()` as an extra field `"cursor": {"data": "<updatedAt>"}` in every REST article and
  comment. `@JsonIgnore` on `getCursor()` removes it; it is an API change (golden files, "Accepted API changes").
  Found in step 01 by the contract tests.
- Order the REST feed: `GET /articles/feed` (`ArticleReadService.findArticlesOfAuthors`) has no `ORDER BY`, so the
  order of its articles depends on the database, while the RealWorld spec returns the most recent articles first
  (`order by A.created_at desc`, as in `queryArticles`). An API change (golden files, "Accepted API changes").
  Found in step 01.
- Fix `Comment.article` in GraphQL: `CommentDatafetcher` puts a `HashMap` into the `localContext` of
  `CommentPayload.comment`, while `ArticleDatafetcher.getCommentArticle` reads a `CommentData` from it, so asking for
  `comment { article { ... } }` fails with `ClassCastException` (`errorType: INTERNAL`, `comment: null`). A bug fix
  that changes the GraphQL API. Found in step 01 by the contract tests; the contract does not ask for that field.
- Use one point of view in `Profile.feed` (GraphQL): `ArticleDatafetcher.userFeed` passes the profile owner as the
  current user, so `favorited` is computed for the owner, while `author.following` is resolved for the viewer. An API
  change (golden files, "Accepted API changes"). Found in step 01.
