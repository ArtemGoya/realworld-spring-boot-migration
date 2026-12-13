# Migration plan: Java 11 + Spring Boot 2.6.3 → Java 25 + Spring Boot 4.x

Each step changes one thing, lives on its own branch, and is closed only when the build is green, the contract
tests pass without changes to their golden files (or every change is recorded in `MIGRATION.md` and approved
explicitly), and the quick runtime check shows no unexplained difference.
The exact Spring Boot 4.x target is decided after step 07.

`main` is treated as production: every closed step is a pull request merged into `main` with a merge commit
(the step's commits stay visible), then tagged and published as a GitHub Release with short notes.
There is no long-lived migration branch.

## Status

| Step | Scope | Status | Branch | Tag |
| --- | --- | --- | --- | --- |
| 00 | Preparation and runtime baseline (Java 11, Boot 2.6.3) | done | `migrate/00-baseline` | `step-00-baseline` |
| 01 | Contract tests of the REST and GraphQL API (Java 11, Boot 2.6.3, tests only) | todo | `migrate/01-contract-tests` | `step-01-contract-tests` |
| 02 | Java 11 → 17 (on Boot 2.6.3) | todo | `migrate/02-java17` | `step-02-java17` |
| 03 | Boot 2.6.3 → 2.7.18 | todo | `migrate/03-boot2.7` | `step-03-boot2.7` |
| 04 | Boot 2.7 → 3.0 | todo | `migrate/04-boot3.0` | `step-04-boot3.0` |
| 05 | Boot 3.0 → 3.5 (minor by minor) | todo | `migrate/05-boot3.5` | `step-05-boot3.5` |
| 06 | Java 17 → 21 (on Boot 3.5) | todo | `migrate/06-java21` | `step-06-java21` |
| 07 | Boot 3.5 → 4.0 | todo | `migrate/07-boot4.0` | `step-07-boot4.0` |
| 08 | Boot 4.0 → chosen 4.x | todo | `migrate/08-boot4.x` | `step-08-boot4.x` |
| 09 | Java 21 → 25 (on Boot 4.x) | todo | `migrate/09-java25` | `step-09-java25` |
| 10 | Summary of the migration (final README, documentation only) | todo | `migrate/10-summary` | `step-10-summary` |
| M | Modernization (separate branches after 10) | todo | `modernize/<topic>` | `modernization` |
| 11 | Summary of the modernization (README update, documentation only) | todo | `modernize/summary` | `step-11-modernization-summary` |

Status values: `todo`, `in progress`, `done`.

## Baseline

The baseline has two parts: the API contract, guarded by automated contract tests from step 01 on, and the runtime
baseline, measured from step 00 on.

### API contract: contract tests (from step 01)

Tests in `io.spring.contract` start the whole application (`@SpringBootTest(webEnvironment = RANDOM_PORT)`), call it
over real HTTP with rest-assured and compare every response with a golden file in `src/test/resources/contract/rest/`
or `src/test/resources/contract/graphql/` (JSONAssert, `STRICT` mode: field order does not matter, missing and extra
fields do, and so does the order of array elements). They run with every `./gradlew clean test`, locally and in CI, so the contract is checked on every commit.

**Fresh data in every test class:** each test class gets its own SQLite database in a temporary file
(`spring.datasource.url` set with `@DynamicPropertySource`), and each test creates its own data with unique names.
Not `jdbc:sqlite::memory:` from the `test` profile: every connection to `:memory:` is a separate, empty database,
so requests served from the connection pool would not see the tables created by Flyway.

**Format first, then normalize:** the token is a JWT with three segments, `createdAt` / `updatedAt` are ISO-8601 with
milliseconds and `Z`, generated ids are not empty. Only after these assertions are the values replaced with fixed
placeholders (`"<token>"`, `"<timestamp>"`, `"<id>"`). The date format is exactly what Jackson 3 can change, so it is
asserted, not only masked.

**Golden files are written once**, in step 01, on Java 11 + Spring Boot 2.6.3. A golden file changed in a later step
is an API change: it is recorded in `MIGRATION.md` (what changed, why, link to the release notes) and approved
explicitly before the step is closed. In step 10,
`git diff step-01-contract-tests -- src/test/resources/contract/` lists every accepted difference for the final README.

**REST coverage** (all 19 endpoints):

- Happy paths: `POST /users`, `POST /users/login`, `GET` / `PUT /user`, `GET /profiles/{username}`,
  `POST` / `DELETE /profiles/{username}/follow`, `POST` / `GET /articles`, `GET /articles/feed`,
  `GET` / `PUT` / `DELETE /articles/{slug}`, `POST` / `DELETE /articles/{slug}/favorite`,
  `GET` / `POST /articles/{slug}/comments`, `DELETE /articles/{slug}/comments/{id}`, `GET /tags`
- List parameters of `GET /articles`: `tag`, `author`, `favorited`, `offset` / `limit`
- Errors, status and body: 401 without a token (`GET /articles/feed`, `GET /user`, `POST /articles`); 403 when
  updating someone else's article and deleting someone else's comment; 404 for an unknown slug; 422 for validation
  errors (shape written by `ErrorResourceSerializer`), a duplicated username and a duplicated article title
- `GET /articles/` with a trailing slash: today's behaviour recorded (it changes in Spring Boot 3.0)

**GraphQL coverage** (`POST /graphql` over HTTP, not `DgsQueryExecutor`, whose API changes between DGS 4 and 11):

- Every query of `type Query` (`article`, `articles` with filters and cursor paging, `feed`, `profile`, ...)
- All 12 mutations: `createUser`, `login`, `updateUser`, `followUser` / `unfollowUser`, `createArticle` /
  `updateArticle` / `deleteArticle`, `favoriteArticle` / `unfavoriteArticle`, `addComment` / `deleteComment`
- Errors: a mutation that needs a token sent without one (shape of `errors` / `extensions` from
  `GraphQLCustomizeExceptionHandler`) and a validation error in `createUser`

### Runtime baseline (from step 00)

Two levels, so that measuring stays cheap: a quick check at the close of every step, which catches regressions, and a
full measurement only three times, for the before/after numbers in the README. Accepted differences are listed in
`MIGRATION.md`.

**Quick check, at the close of every step** (a few minutes; recorded in the step's entry in `MIGRATION.md` and
compared with the previous step):

- Number of tests (passed / skipped); line coverage from the JaCoCo report (from step 01)
- One start of the boot jar on a fresh database: startup log checked for errors and new warnings, Flyway output and
  the security filter chain
- Size of the boot jar; size of the container image once `bootBuildImage` works

**Full measurement, in steps 00, 10 and 11 only** (recorded into `migration/baseline/<step-id>/`; step 10 measures the
final state of the migration, after step 09):

- Startup log of the first start on a fresh database
- Startup time: one warm-up start, then the median of 3 starts; both numbers from the log line
  "Started RealWorldApplication in X seconds (JVM running for Y)" (Boot 3+: "process running for Y")
- Memory after startup: `jcmd <pid> GC.run`, then `jcmd <pid> GC.heap_info` (live heap); working set of the
  process; JVM flags (`jcmd <pid> VM.flags`). Default JVM settings, no `-Xmx`
- Time of `./gradlew clean test`: one warm-up run, then the median of 3
- Size of the boot jar; size of the container image (N/A in step 00), with the builder noted: most of the image
  difference comes from the Paketo builder and its base image, not from the application
- Known vulnerabilities in the dependencies: `trivy rootfs` on the boot jar (Trivy reads JAR files in
  `rootfs` mode, not in `fs` mode), number of Critical and High findings, with the Trivy version and the date of its
  database

**Always measured the same way:** same machine and conditions, the step's JDK, `./gradlew clean bootJar`, `dev.db`
deleted before every start, the application started from the boot jar in `build/libs/` (not the `-plain` jar, not
`bootRun`). The method is written down in `MIGRATION.md` in step 00 and not changed afterwards. The numbers come from
a laptop and are indicative; no load test.

- **Packaging:** `./gradlew bootBuildImage` builds an image and the container starts. N/A in step 00: the Spring Boot
  2.6 plugin calls the Docker API 1.24, which the local Docker Engine rejects (its minimum API
  version is recorded in `MIGRATION.md`). The cause is recorded
  in `MIGRATION.md`; the check is required again from the first step in which the image builds.

## Before every step

- [ ] Previous step closed: pull request merged into `main`, CI green, tag created
- [ ] New branch for this step only, named as in the Status table
- [ ] Migration guide and release notes from the step's references read; what applies to this project written down
- [ ] Entry in `MIGRATION.md`: what changes, what is expected, risks
- [ ] No deprecation warnings left from the current version that the target version removes
- [ ] Target versions of DGS, MyBatis, jjwt, rest-assured and spotless checked
- [ ] Gradle compatible with the target JDK and the Spring Boot plugin
- [ ] Plan of the step proposed by Claude and approved by me before any code change

## After every step

- [ ] `./gradlew clean test spotlessCheck` passes on the step's JDK, locally and in CI (same command, same JDK
      distribution)
- [ ] Test count equal to or higher than after the previous step; no new skipped, disabled or deleted tests; no new compiler warnings, or each one explained
- [ ] Application starts without errors or new warnings in the startup log
- [ ] Contract tests pass without changes to the golden files from step 02 on (`git diff main -- src/test/resources/contract/` is empty);
      every changed golden file is recorded in `MIGRATION.md` and approved explicitly
- [ ] Quick runtime check done (see Baseline → Runtime baseline), recorded in the `MIGRATION.md` entry and compared
      with the previous step (coverage: from step 01); every new difference fixed, or accepted and explained
- [ ] Flyway creates the tables on a clean database (`dev.db` deleted before the start)
- [ ] `./gradlew bootBuildImage` works and the container starts (N/A until the step recorded in `MIGRATION.md`)
- [ ] `spring-boot-properties-migrator`, if added for the step, reports nothing and is removed
- [ ] Whole diff reviewed, first by me, then with Claude; nothing unrelated to the step
- [ ] `MIGRATION.md` entry completed: what broke, root cause, fix, time spent, open debts, and where Claude's
      suggestions were wrong or incomplete
- [ ] `README.md` reflects the current state (required JDK, Spring Boot version, step)
- [ ] Pull request merged into `main` with a merge commit; tag and GitHub Release created

## Step 00: preparation and runtime baseline

Repository and CI, in this order (a required status check can be selected only after it has run once):

- [x] CI runs on push and pull requests in this repository (GitHub Actions are disabled by default in forks).
      `.github/workflows/gradle.yml` updated to current action versions (`actions/checkout`, `actions/setup-java` with
      `cache: gradle`); the `@v2` actions, especially `actions/cache@v2`, no longer work on GitHub. CI runs
      `./gradlew clean test spotlessCheck` (today it runs only `clean test`)
- [x] The same JDK distribution locally and in CI: Eclipse Temurin (`distribution: temurin`, today `zulu`), so that
      test results and metrics do not depend on the vendor
- [x] `./gradlew clean test spotlessCheck` passes on JDK 11, locally and in CI
- [x] `main` protected: changes only through pull requests, the CI check must pass before merging
- [x] `.github/pull_request_template.md` committed (short "After every step" checklist)

Starting point:

- [x] Red tests and format violations on the starting point fixed or explicitly documented. Known: `spotlessCheck`
      fails on `DefaultJwtServiceTest` (line too long since upstream commit `9d96868`, "chore: upgrade jjwt
      dependency"); fixed with `spotlessApply` in a separate commit with no other change
- [x] Gradle deprecation warnings listed with `./gradlew clean test spotlessCheck --warning-mode all` in `MIGRATION.md`; they
      become errors in Gradle 8 (step 06)
- [x] Compiler deprecation warnings listed in `MIGRATION.md`
- [x] Dependency tree saved to `migration/dependencies-step-00.txt`
- [x] Full runtime measurement recorded into `migration/baseline/step-00/` and committed (see Baseline → Runtime
      baseline); the API contract is captured in step 01
- [x] `MIGRATION.md` filled in: starting point, measuring method of the runtime baseline, `bootBuildImage` N/A with
      its cause, initial "Modernization backlog"

Documentation:

- [x] `README.md`: an "About this project" section at the top (upstream link, goal, target stack, links to
      `MIGRATION-PLAN.md` and `MIGRATION.md`); CI badge points to this repository; original credits and `LICENSE` kept

## Step 01: contract tests (on Java 11 + Boot 2.6.3)

Adds tests only: no version bump and no change in `src/main`. The API contract is captured on the original stack,
before the first version change (see Baseline → API contract).

- [ ] Base class in `io.spring.contract`: random port, SQLite in a temporary file per test class, helpers to register,
      log in and get a token. Global lists (`GET /articles` without filters, `GET /tags`, GraphQL `articles` without
      filters and `tags`) in separate classes (REST and GraphQL), data created once in `@BeforeAll`, read-only tests
- [ ] Golden file holds the status and the body (`{"status": 422, "body": {...}}`), so that a diff of the golden files
      also shows status changes
- [ ] Record mode: with the environment variable `CONTRACT_RECORD=true` a test writes the normalized response to its
      golden file and fails; without it a missing golden file is a failure
- [ ] Normalizer: format assertions first, then placeholders (`<token>`, `<timestamp>`, `<id>`, `<cursor>`); the
      `timestamp` of the default Spring Boot error body (403, 404) has its own pattern (`+00:00`, not `Z`)
- [ ] Arrays without a guaranteed order compared without order (sorted in the normalizer or a comparator without
      strict array order), since `STRICT` also checks array order: `GET /tags` (`select name from tags`, no
      `ORDER BY`), `tagList` and `GET /articles/{slug}/comments` (`CommentReadService.findByArticleId`, no
      `ORDER BY`; the GraphQL comments are ordered by `created_at`). `GET /articles/feed`
      (`ArticleReadService.findArticlesOfAuthors`) has no `ORDER BY` either: its test has exactly one article of a
      followed author (and one of an author who is not followed), so the order does not matter. Test data for
      article lists created so that the `created_at` order is unambiguous
- [ ] REST: happy paths of all 19 endpoints and the list parameters, one commit
- [ ] REST: errors and security (401, 403, 404, 422, trailing slash), one commit
- [ ] GraphQL: queries, mutations and errors over `POST /graphql`, one commit
- [ ] `jacoco` plugin (built into Gradle) in `build.gradle`: HTML report as a metric, no threshold;
      the types generated by DGS codegen (`io.spring.graphql.types`) excluded from the report
- [ ] Two runs in a row give the same result: no dependence on test order or on time
- [ ] Mutation check, locally and not committed: a changed date format in `JacksonCustomizations`, a renamed field in
      `ErrorResourceSerializer`, a removed rule in `WebSecurityConfig`; each one makes a contract test fail
- [ ] `git diff main -- src/main` is empty; the only change in `build.gradle` is `jacoco` and its report
      configuration
- [ ] `MIGRATION.md`: test count before and after, line coverage

References: [Testing with a running server (Spring Boot 2.6)](https://docs.spring.io/spring-boot/docs/2.6.x/reference/html/features.html#features.testing.spring-boot-applications.with-running-server),
[REST Assured usage](https://github.com/rest-assured/rest-assured/wiki/Usage),
[JSONAssert](https://github.com/skyscreamer/JSONassert),
[SQLite in-memory databases](https://www.sqlite.org/inmemorydb.html),
[Gradle JaCoCo plugin](https://docs.gradle.org/current/userguide/jacoco_plugin.html)

## Step 02: Java 11 → 17 (on Boot 2.6.3)

- [ ] `sourceCompatibility = '11'` replaced with `java { toolchain { languageVersion = JavaLanguageVersion.of(17) } }`
- [ ] Gradle wrapper 7.4 → latest 7.6.x (Boot 3 needs it later anyway)
- [ ] Spotless and google-java-format bumped to versions that run on JDK 17; reformatting caused by the new
      google-java-format, if any, committed separately (`spotlessApply` only, no other change)
- [ ] CI uses JDK 17
- [ ] No `InaccessibleObjectException` at runtime (strong encapsulation of JDK internals, JEP 403)

References: [Oracle JDK Migration Guide](https://docs.oracle.com/en/java/javase/25/migrate/),
[Gradle compatibility matrix](https://docs.gradle.org/current/userguide/compatibility.html)

## Step 03: Spring Boot 2.6.3 → 2.7.18

- [ ] Boot plugin 2.7.18, `io.spring.dependency-management` bumped accordingly
- [ ] `mybatis-spring-boot-starter` and `-test` 2.2.2 → 2.3.x
- [ ] Netflix DGS 4.9 → latest 5.x (major bump, last line for Boot 2); DGS codegen plugin version checked separately
- [ ] `WebSecurityConfig`: `WebSecurityConfigurerAdapter` → `SecurityFilterChain` bean with the lambda DSL, no `.and()`;
      access rules unchanged (public: `OPTIONS`, `/graphql`, `/graphiql`, `POST /users`, `POST /users/login`,
      `GET /articles/**`, `GET /profiles/**`, `GET /tags`; `GET /articles/feed` and everything else needs a token)
- [ ] Contract tests of the access rules (401, 403, public endpoints) pass without golden file changes
- [ ] `GraphQLCustomizeExceptionHandler`: the deprecated `DataFetcherExceptionHandler.onException` replaced with
      `handleException` (later graphql-java versions, used by DGS 6+, no longer have it)
- [ ] No deprecation warnings left from Boot 2.x

References: [Spring Boot 2.7 Release Notes](https://github.com/spring-projects/spring-boot/wiki/Spring-Boot-2.7-Release-Notes),
[Spring Security 5.8 → 6 preparation](https://docs.spring.io/spring-security/reference/5.8/migration/index.html)

## Step 04: Spring Boot 2.7 → 3.0

- [ ] `javax.validation` and `javax.servlet` → `jakarta.*`; `javax.crypto` stays
- [ ] DGS 5 → 6.x with a matching codegen plugin; `GraphQLCustomizeExceptionHandler` and GraphQL auth errors checked
- [ ] `mybatis-spring-boot-starter` 3.0.x, `rest-assured` 5.x
- [ ] Spring Security 6: `authorizeHttpRequests` + `requestMatchers`; 422 validation responses are not turned into 401/403
      (authorization now applies to the `ERROR` dispatch)
- [ ] Trailing slash matching is off: the contract test for `GET /articles/` fails as expected; the new behaviour is accepted (golden file updated, `MIGRATION.md` entry) or handled
- [ ] `spring-boot-properties-migrator` added for this step, no warnings, then removed

References: [Spring Boot 3.0 Migration Guide](https://github.com/spring-projects/spring-boot/wiki/Spring-Boot-3.0-Migration-Guide),
[Upgrading to Spring Framework 6.x](https://github.com/spring-projects/spring-framework/wiki/Upgrading-to-Spring-Framework-6.x),
[OpenRewrite: Spring Boot 2 → 3](https://docs.openrewrite.org/running-recipes/popular-recipe-guides/migrate-to-spring-3),
[DGS versions](https://github.com/netflix/dgs-framework)

## Step 05: Spring Boot 3.0 → 3.5

- [ ] One minor at a time (3.1 → 3.2 → 3.3 → 3.4 → 3.5), release notes read for each
- [ ] Gradle version supported by each target minor (Boot 3.4 and 3.5: 7.6.4+ or 8.4+, so the 7.6.x from step 02 still works)
- [ ] Verified: all mapper parameters use `@Param`, all `@PathVariable`, `@RequestParam` and `@InputArgument` arguments are named; not affected by the Spring Framework 6.1 `-parameters` change
- [ ] `@MockBean` → `@MockitoBean` (9 test classes)
- [ ] DGS 6 → 10, one major at a time (DGS 8+ runs on Spring for GraphQL)
- [ ] jjwt 0.11 → 0.12 as a separate commit (`parserBuilder()` / `setSigningKey` / `parseClaimsJws` → `parser().verifyWith(...)` / `parseSignedClaims(...)`)
- [ ] Zero deprecation warnings on 3.5

References: Spring Boot 3.1–3.5 release notes on the [Spring Boot wiki](https://github.com/spring-projects/spring-boot/wiki),
[OpenRewrite Spring Boot 3.x recipes](https://docs.openrewrite.org/recipes/java/spring/boot3)

## Step 06: Java 17 → 21 (on Boot 3.5)

- [ ] Gradle wrapper 7.6.x → 8.x, at least 8.5: Gradle 7.6 supports Java 21 neither as a toolchain (needs 8.4+) nor to run on (needs 8.5+).
      Not a Spring Boot bump, so it belongs to this step; Boot 3.5 accepts Gradle 8.4+
- [ ] Gradle deprecation warnings from step 00 gone. Known: Spotless `target project.fileTree(project.rootDir)`
      (`build.gradle`) starts at the project root and overlaps the `build/` outputs of other tasks (for example the
      DGS codegen), so `spotlessJava` reads locations produced by tasks it does not depend on; Gradle 8 fails on that.
      Cause and fix confirmed against the warning text recorded in step 00
- [ ] Toolchain and CI on JDK 21
- [ ] Mockito configured as a `-javaagent` for tests (dynamic agent loading warning, JEP 451)
- [ ] Date/time string assertions checked (CLDR changes since JDK 20, e.g. narrow no-break space in some formats)

## Step 07: Spring Boot 3.5 → 4.0

- [ ] Gradle 8.14+ or 9.x
- [ ] `flyway-core` → `spring-boot-starter-flyway` (without it no tables are created)
- [ ] `spring-boot-starter-web` → `spring-boot-starter-webmvc`; test starters `spring-boot-starter-webmvc-test`
      (8 `@WebMvcTest` classes) and `spring-boot-starter-security-test`
- [ ] `JacksonCustomizations` and `ErrorResourceSerializer` (with `@JsonSerialize` on `ErrorResource`) moved to Jackson 3
      (`tools.jackson`, renamed classes). `com.fasterxml.jackson.annotation.*` stays unchanged, but `@JsonSerialize` comes
      from databind and moves to `tools.jackson.databind.annotation`. Both can still compile against the Jackson 2
      that `jjwt-jackson` brings, while Spring silently stops using them: dates and the 422 error shape change
- [ ] `spring.jackson.deserialization.UNWRAP_ROOT_VALUE` still effective (wrapped request bodies accepted); contract tests pass without golden file changes
- [ ] Decision on `jjwt-jackson` (keeps Jackson 2 on the classpath) logged in `MIGRATION.md`
- [ ] DGS 11+, `mybatis-spring-boot-starter` 4.0.x
- [ ] Any `spring-boot-starter-classic` / Jackson 2 shim is logged as debt with a plan to remove it

References: [Spring Boot 4.0 Migration Guide](https://github.com/spring-projects/spring-boot/wiki/Spring-Boot-4.0-Migration-Guide),
[Upgrading to Spring Framework 7.x](https://github.com/spring-projects/spring-framework/wiki/Upgrading-to-Spring-Framework-7.x),
[Spring Security 7 migration](https://docs.spring.io/spring-security/reference/migration/index.html),
[OpenRewrite: Spring Boot 4.0](https://docs.openrewrite.org/recipes/java/spring/boot4/upgradespringboot_4_0-community-edition),
[MyBatis Spring Boot Starter versions](https://mybatis.org/spring-boot-starter/mybatis-spring-boot-autoconfigure/)

## Step 08: Spring Boot 4.0 → chosen 4.x

Boot 4.0 loses OSS support on 2026-12-31, so by the time step 07 is done it will most likely be out of support:
step 07 is a pass-through on the way to 4.1 or 4.2, done first only because the 4.0 migration guide assumes 3.5 as the start.

- [ ] Target chosen and logged: OSS support (4.0 until 2026-12-31, 4.1 until 2027-07-31, 4.2 until 2027-12-31),
      DGS and MyBatis releases compatible with it
- [ ] Release notes of every minor up to the target read ("Upgrading from …" sections)
- [ ] Zero deprecation warnings before each minor bump
- [ ] Compatibility shims from 07 removed

References: [Spring Boot 4.1 Release Notes](https://github.com/spring-projects/spring-boot/wiki/Spring-Boot-4.1-Release-Notes),
[Spring Boot 4.2 Release Notes](https://github.com/spring-projects/spring-boot/wiki/Spring-Boot-4.2-Release-Notes)

## Step 09: Java 21 → 25 (on Boot 4.x)

- [ ] Gradle 9.1.0+ (first version that supports Java 25 both as a toolchain and to run on); Boot 4.x accepts Gradle 9
- [ ] Toolchain and CI on JDK 25
- [ ] Lombok still processed (annotation processing is off by default since JDK 23; Lombok is already an explicit `annotationProcessor`)
- [ ] No `sun.misc.Unsafe` memory-access warnings at startup (JDK 24); if present, the library causing them is bumped

## Step 10: summary of the migration

Documentation only: no change in `src/main`, `build.gradle` or the tests. The final README template is kept outside
the repository.

- [ ] Full runtime measurement of the final migration state recorded into `migration/baseline/step-10/` and compared
      with step 00, known vulnerabilities included (see Baseline → Runtime baseline)
- [ ] Known vulnerabilities compared on the same Trivy database: the boot jar of `step-00-baseline` built again (on
      JDK 11) and scanned on the same day as the final jar, because the counts in step 00 depend on the database of
      that day; both counts and the libraries whose findings are gone go to the README
- [ ] Accepted API changes listed with `git diff step-01-contract-tests -- src/test/resources/contract/` and checked
      against "Accepted API changes" in `MIGRATION.md`
- [ ] `README.md` rewritten for the final state from the template, replacing the "About this project" section:
      before/after stack table, metrics against the step 00 runtime baseline, migration path with pull requests and
      releases, the most interesting `MIGRATION.md` entries, where Claude's suggestions were wrong or incomplete.
      "Modernization after the migration" left out until step 11
- [ ] Original README moved to `docs/UPSTREAM_README.md` and linked in the Credits section

## Step M: Modernization (separate branches after step 10)

Starts only when step 10 is done. Source: the "Modernization backlog" in `MIGRATION.md`, collected during the
migration steps. Each item is its own commit (or its own branch if large), and the contract tests must pass without golden file changes.

- [ ] Modern Java in the codebase: records for DTOs/params, pattern matching, switch expressions, text blocks
- [ ] Replace joda-time with `java.time` (affects `JacksonCustomizations` and MyBatis type handlers)
- [ ] Replace Netflix DGS with Spring for GraphQL
- [ ] Virtual threads (`spring.threads.virtual.enabled=true`); no performance claim without a load test, which is
      out of scope
- [ ] JVM options: `-XX:+UseCompactObjectHeaders` and AOT cache; startup time and memory measured before and after
      with the method from `MIGRATION.md`
- [ ] Remaining items from the backlog

## Step 11: summary of the modernization

Documentation only, after every modernization item is merged.

- [ ] Full runtime measurement after the modernization recorded into `migration/baseline/step-11/` and compared with
      step 10 and step 00
- [ ] "Modernization after the migration" section of `README.md` filled in from the template: only what was actually
      done, with the measured effect and links
- [ ] Before/after table and badges updated where the modernization changed the stack (e.g. Spring for GraphQL instead
      of DGS, `java.time` instead of joda-time)
- [ ] Backlog items that were not done marked as such in `MIGRATION.md`
