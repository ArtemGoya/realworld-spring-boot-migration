# Migration plan: Java 11 + Spring Boot 2.6.3 → Java 25 + Spring Boot 4.x

Each step changes one thing, lives on its own branch, and is closed only when the build is green, the contract
tests pass without changes to their golden files (or every change is recorded in `MIGRATION.md` and approved
explicitly), and the quick runtime check shows no unexplained difference.
The Spring Boot 4.x target, decided in step 08: 4.2.1.

`main` is treated as production: every closed step is a pull request merged into `main` with a merge commit
(the step's commits stay visible), then tagged and published as a GitHub Release with short notes.
There is no long-lived migration branch.

## Status

| Step | Scope | Status | Branch | Tag |
| --- | --- | --- | --- | --- |
| 00 | Preparation and runtime baseline (Java 11, Boot 2.6.3) | done | `migrate/00-baseline` | `step-00-baseline` |
| 01 | Contract tests of the REST and GraphQL API (Java 11, Boot 2.6.3, tests only) | done | `migrate/01-contract-tests` | `step-01-contract-tests` |
| 02 | Java 11 → 17 (on Boot 2.6.3) | done | `migrate/02-java17` | `step-02-java17` |
| 03 | Boot 2.6.3 → 2.7.18 | done | `migrate/03-boot2.7` | `step-03-boot2.7` |
| 04 | Boot 2.7 → 3.0 | done | `migrate/04-boot3.0` | `step-04-boot3.0` |
| 05 | Boot 3.0 → 3.5 (minor by minor) | done | `migrate/05-boot3.5` | `step-05-boot3.5` |
| 06 | Java 17 → 21 (on Boot 3.5) | done | `migrate/06-java21` | `step-06-java21` |
| 07 | Boot 3.5 → 4.0 | done | `migrate/07-boot4.0` | `step-07-boot4.0` |
| 08 | Boot 4.0 → 4.2.1 (through 4.1.3) | done | `migrate/08-boot4.x` | `step-08-boot4.2` |
| 09 | Java 21 → 25 (on Boot 4.2.1) | done | `migrate/09-java25` | `step-09-java25` |
| 10 | Summary of the migration (final README, documentation only) | done | `migrate/10-summary` | `step-10-migration-summary` |
| M | Modernization (separate branches after 10) | done | `modernize/<topic>` | `modernization` |
| 11 | Summary of the modernization (README update, documentation only) | in progress | `modernize/summary` | `step-11-modernization-summary` |

Status values: `todo`, `in progress`, `done`.

## Baseline

Two parts: the API contract, guarded by contract tests from step 01 on, and the runtime baseline, measured from
step 00 on.

### API contract: contract tests (from step 01)

Tests in `io.spring.contract` start the whole application on a random port, call every REST endpoint and GraphQL
operation over HTTP and compare status and body with golden files in `src/test/resources/contract/` (JSONAssert
`STRICT`). They run with every `./gradlew clean test`, locally and in CI.

**Golden files are written once**, in step 01, on Java 11 + Spring Boot 2.6.3. A golden file changed in a later step
is an API change: recorded in "Accepted API changes" in `MIGRATION.md` and approved explicitly before the step is
closed. In step 10, `git diff step-01-contract-tests -- src/test/resources/contract/` lists every accepted change.

### Runtime baseline (from step 00)

The method is written down once, in "Measuring method" in `MIGRATION.md`; differences that are accepted are listed
there as well.

**Quick check, at the close of every step**, compared with the previous step:

- Tests (passed / skipped); line and instruction coverage from the JaCoCo report (from step 01)
- One start of the boot jar on a fresh database: no errors or new warnings in the log, Flyway applies the migrations
- Size of the boot jar; size of the container image once `bootBuildImage` works (N/A while the cause recorded in
  `MIGRATION.md` holds)

**Full measurement, in steps 00, 10 and 11 only** (into `migration/baseline/<step-id>/`): startup time, memory after
startup, time of `./gradlew clean test`, jar and image size, known vulnerabilities (Trivy, Critical and High).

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

- [ ] `./gradlew clean test spotlessCheck` passes on the step's JDK, locally and in CI
- [ ] Test count not lower than after the previous step; no new skipped, disabled or deleted tests; no new compiler
      warnings, or each one explained
- [ ] Contract tests pass without golden file changes (`git diff main -- src/test/resources/contract/` is empty), or
      every change is recorded in `MIGRATION.md` and approved explicitly
- [ ] Quick runtime check done and compared with the previous step; every difference fixed, or accepted and explained
- [ ] `./gradlew bootBuildImage` works and the container starts (N/A until the step recorded in `MIGRATION.md`)
- [ ] `spring-boot-properties-migrator`, if added for the step, reports nothing and is removed
- [ ] Whole diff reviewed, first by me, then with Claude; nothing unrelated to the step
- [ ] `MIGRATION.md` entry completed: problems (symptom, root cause, fix), debts, where Claude was wrong, time spent
- [ ] `README.md` reflects the current state (required JDK, Spring Boot version, step)
- [ ] Pull request merged into `main` with a merge commit; tag and GitHub Release created

## Step 00: preparation and runtime baseline

Details and results: "Starting point (step 00)" in `MIGRATION.md`.

- [x] CI on current GitHub Actions, Temurin JDK 11 locally and in CI, running `./gradlew clean test spotlessCheck`
- [x] `main` protected (pull requests only, CI must pass); pull request template committed
- [x] Starting point green: the `spotlessCheck` failure inherited from upstream fixed in a separate commit
- [x] Gradle and compiler deprecation warnings and the dependency tree recorded (`migration/dependencies-step-00.txt`)
- [x] Full runtime measurement in `migration/baseline/step-00/`
- [x] `README.md`: "About this project" section, CI badge of this repository, original credits and `LICENSE` kept

## Step 01: contract tests (on Java 11 + Boot 2.6.3)

Tests only: no version bump and no change in `src/main`. Details and results: "Step 01" in `MIGRATION.md`.

- [x] Contract tests of all 19 REST endpoints (happy paths, list parameters, errors, security) and of the GraphQL
      queries, mutations and errors over `POST /graphql`
- [x] Golden files with status and body; volatile values checked against their format, then replaced with
      placeholders; record mode with `CONTRACT_RECORD=true`
- [x] Fresh SQLite database per test class; results independent of test order and time (two runs in a row)
- [x] Mutation check (local): a changed date format, a renamed error field and a removed security rule each fail a
      contract test
- [x] JaCoCo coverage report as a metric, without the types generated by DGS codegen
- [x] `git diff main -- src/main` empty

## Step 02: Java 11 → 17 (on Boot 2.6.3)

Details and results: "Step 02" in `MIGRATION.md`.

- [x] `sourceCompatibility = '11'` replaced with `java { toolchain { languageVersion = JavaLanguageVersion.of(17) } }`
- [x] Gradle wrapper 7.4 → latest 7.6.x (Boot 3 needs it later anyway)
- [x] Spotless and google-java-format bumped to versions that run on JDK 17; reformatting caused by the new
      google-java-format, if any, committed separately (`spotlessApply` only, no other change)
- [x] CI uses JDK 17
- [x] No `InaccessibleObjectException` at runtime (strong encapsulation of JDK internals, JEP 403)

References: [Oracle JDK Migration Guide](https://docs.oracle.com/en/java/javase/25/migrate/),
[Gradle compatibility matrix](https://docs.gradle.org/current/userguide/compatibility.html)

## Step 03: Spring Boot 2.6.3 → 2.7.18

Everything that can be done on Boot 2.7 to prepare for Boot 3 is done here, so step 04 holds only the changes that
need Boot 3 itself (jakarta, Spring Framework 6). Details and results: "Step 03" in `MIGRATION.md`.

- [x] Boot plugin 2.7.18, `io.spring.dependency-management` 1.0.11 → 1.0.15.RELEASE (the version Boot 2.7.18 uses);
      Gradle warning `GradleVersion.getNextMajor()` from step 02 checked
- [x] `mybatis-spring-boot-starter` and `-test` 2.2.2 → 2.3.2 (last line for Boot 2)
- [x] `graphql-java` and Kotlin versions forced by the Boot 2.7 BOM checked (`dependencyInsight`): Boot 2.7 manages
      graphql-java 18.5, DGS 5.6.2 is built on 19.11
- [x] Netflix DGS 4.9.21 → 5.6.2 (last 5.x, last line for Boot 2); GraphQL golden files compared
- [x] DGS codegen 5.0.6 → the latest version that runs on Gradle 7.6, generated code compared; if it needs Gradle 8 or
      jakarta, it stays for step 04 with the reason recorded
- [x] `rest-assured` 4.5.1 → 5.x (`spring-mock-mvc` supports Spring 5 and 6 since 5.1.0; Groovy 3 → 4)
- [x] `GraphQLCustomizeExceptionHandler`: the deprecated `DataFetcherExceptionHandler.onException` replaced with
      `handleException` (later graphql-java versions, used by DGS 7+, no longer have it)
- [x] `WebSecurityConfig`: `WebSecurityConfigurerAdapter` → `SecurityFilterChain` bean with the lambda DSL, no `.and()`;
      access rules unchanged (public: `OPTIONS`, `/graphql`, `/graphiql`, `POST /users`, `POST /users/login`,
      `GET /articles/**`, `GET /profiles/**`, `GET /tags`; `GET /articles/feed` and everything else needs a token)
- [x] Spring Security 5.7.11 → 5.8.x (`ext['spring-security.version']`), then the applicable "Preparing for 6.0" items,
      one commit each: `authorizeHttpRequests` with authorization of all dispatcher types (422 validation responses
      are not turned into 401/403), `requestMatchers`, explicit save of the `SecurityContext` if needed
- [x] Contract tests of the access rules (401, 403, public endpoints) pass without golden file changes
- [x] `ContractTestBase`: `@LocalServerPort` from `org.springframework.boot.web.server` (deprecated in 2.7, removed in
      3.0) replaced with its successor in `spring-boot-test`
- [x] No deprecation warnings left from Boot 2.x and Spring Security 5.8

References: [Spring Boot 2.7 Release Notes](https://github.com/spring-projects/spring-boot/wiki/Spring-Boot-2.7-Release-Notes),
[Spring Security without the WebSecurityConfigurerAdapter](https://spring.io/blog/2022/02/21/spring-security-without-the-websecurityconfigureradapter),
[Spring Security 5.8: Preparing for 6.0](https://github.com/spring-projects/spring-security/blob/5.8.x/docs/modules/ROOT/pages/migration/index.adoc)
(the 5.8 docs are no longer on docs.spring.io),
[REST Assured changelog](https://github.com/rest-assured/rest-assured/blob/master/changelog.txt)

## Step 04: Spring Boot 2.7 → 3.0

- [x] Boot plugin 2.7.18 → 3.0.13 (last 3.0.x), `io.spring.dependency-management` 1.0.15 → 1.1.4 (the version Boot
      3.0.13 uses); Gradle 7.6.6 stays (Boot 3.0 needs 7.5+)
- [x] `javax.validation` and `javax.servlet` → `jakarta.*` (20 files in `src/main`, none in `src/test`); `javax.crypto`
      stays. OpenRewrite `JavaxValidationMigrationToJakartaValidation` and `JavaxServletToJakartaServlet` run through
      the init script `migration/rewrite.gradle` (the plugin is not added to `build.gradle`), one commit per recipe,
      diff reviewed; the import order fixed in a separate `spotlessApply` commit
- [x] DGS 5 → 6.0.5, the last 6.x (codegen stays on 5.12.4 unless DGS 6 needs a newer one);
      `GraphQLCustomizeExceptionHandler` and GraphQL auth errors checked. DGS 6.0.5 is still on graphql-java 19 (its BOM:
      `[19.5, 20)`, resolved to 19.11); the DGS `mavenBom` from step 03 stays, otherwise the Boot 3.0 BOM forces 19.5.
      graphql-java 20 comes with DGS 7 in step 05
- [x] `mybatis-spring-boot-starter` and `-test` 3.0.2, the last version built on Boot 3.0 (its parent pom checked); the
      current compatibility table lists 3.0.x for Boot 3.2+, so 3.0.3+ comes in step 05
- [x] Spring Security 6.0 from the Boot BOM (6.0.8): the `spring-security.version` override from step 03 removed; the
      code is already on the 6.0 API (step 03). The `/error` rule stays: Boot 3.0 drops `ErrorPageSecurityFilter`, but
      `shouldFilterAllDispatcherTypes(true)` still authorizes the `ERROR` dispatch; the 403 responses keep their JSON body
- [x] The other version overrides from step 03 checked against the Boot 3.0.13 BOM with `dependencyInsight`:
      `kotlin.version` removed, because DGS 6.0.5 requires Kotlin 1.7.22, the version of the Boot 3.0.13 BOM (the
      override 1.7.20 would downgrade it);
      `rest-assured.version` 5.3.2 kept, because Boot 3.0.13 manages 5.2.1 (removed in step 05); explicit `sqlite-jdbc`
      3.36.0.3 unchanged
- [x] `CustomizeExceptionHandler`: `ResponseEntityExceptionHandler` overrides take `HttpStatusCode` (Spring Framework 6)
- [x] Problem details: Spring Framework 6 `ResponseEntityExceptionHandler` answers `HttpMessageNotReadableException` with
      a `ProblemDetail` body instead of an empty one (status 400 unchanged). The diffs in
      `rest/errors/login-with-malformed-body.json` and `rest/errors/register-without-root-object.json` accepted
      (`MIGRATION.md` entry, explicit approval). 415 changes the same way (checked by hand) and has no contract test
- [x] Trailing slash matching is off: the contract test for `GET /articles/` fails as expected (200 → 404); accepted
      (golden file updated, `MIGRATION.md` entry), because `setUseTrailingSlashMatch(true)` is deprecated in 6.0 and
      removed in Spring Framework 7 (step 07)
- [x] GraphQL error golden files (`me-without-token`, `errorType: INTERNAL`, `locations`) compared after DGS 6: no diffs
- [x] `spring-boot-properties-migrator` added for this step, no warnings, then removed
- [x] `bootBuildImage` checked: Boot 3.0 still calls Docker API v1.24, N/A

References: [Spring Boot 3.0 Migration Guide](https://github.com/spring-projects/spring-boot/wiki/Spring-Boot-3.0-Migration-Guide),
[Upgrading to Spring Framework 6.x](https://github.com/spring-projects/spring-framework/wiki/Upgrading-to-Spring-Framework-6.x),
[OpenRewrite: Spring Boot 2 → 3](https://docs.openrewrite.org/running-recipes/popular-recipe-guides/migrate-to-spring-3),
[DGS versions](https://github.com/netflix/dgs-framework)

## Step 05: Spring Boot 3.0 → 3.5

One branch and one pull request, one commit per minor (3.1 → 3.2 → 3.3 → 3.4 → 3.5): each holds the Boot bump, the
DGS major on the graphql-java line of that minor's BOM and only what that minor forces, and `./gradlew clean test`
passes after each. The quick
runtime check, `spring-boot-properties-migrator` and the review are done once, on 3.5. A jump 3.0 → 3.5 would bring
DGS 6 → 10 at once, the switch to Spring for GraphQL included, together with Flyway 10/11 and Spring Framework 6.1/6.2,
so a failure would have several possible causes.

- [x] One minor at a time, release notes read for each ("Upgrading from …" and deprecations): 3.1.12, 3.2.12, 3.3.13,
      3.4.13, 3.5.16
- [x] Gradle version supported by each target minor (Boot 3.4 and 3.5: 7.6.4+ or 8.4+, so the 7.6.x from step 02 still works)
- [x] DGS 6 → 10, one major per Boot minor, paired by graphql-java, not by the Boot version DGS is built on (DGS 7.6.0
      and 8.0.0 are both built on Boot 3.0.8): 3.1 → DGS 7.6.0, 3.2 → 8.7.1, 3.3 → 9.2.2, 3.4 → 10.1.2 (graphql-java
      22.3; 10.2+ needs Boot 3.5), 3.5 → 10.6.0. Kotlin checked after each bump with `dependencyInsight`: never
      downgraded (DGS 10 is compiled with Kotlin 2.1 but requires `kotlin-stdlib` 1.9.20; Boot 3.4/3.5 give 1.9.25).
      `mavenBom graphql-dgs-platform` removed with DGS 8.7.1 on Boot 3.2 (Key decisions)
- [x] DGS on Spring for GraphQL: not the default in DGS 9 (the old `graphql-dgs-spring-boot-starter` keeps the old
      engine and logs `LegacyStarterWarning`), so the starter was switched to `graphql-dgs-spring-graphql-starter` on
      DGS 9.2.2 in its own commit, before DGS 10 removes the old engine. The `SecurityContext` still reaches the
      datafetchers (the DGS flavor turns async dispatch off), `GraphQLCustomizeExceptionHandler` and `@RequestHeader`
      still work; `/graphiql` checked by hand. The request body needed an own JSON converter (`MIGRATION.md`). GraphQL
      error golden files changed with DGS 8 (`locations`), recorded and approved
- [x] DGS codegen stays on 5.12.4: its generated code compiles and works with DGS 10.6.0 (contract tests), so no
      version bump forces it; whether newer versions run on Gradle 7.6 was not checked. Moved to step 06 (Gradle 8)
- [x] Flyway 9 → 10 (Boot 3.3; Boot 3.2 still manages 9.22) → 11.7.2 (Boot 3.5): SQLite is still in `flyway-core`
      (checked in the jars), works with `sqlite-jdbc` 3.36.0.3; V1 applied on a fresh database
- [x] `mybatis-spring-boot-starter` and `-test` 3.0.2 → 3.0.3 (Boot 3.2) → 3.0.4 (Boot 3.4) → 3.0.5 (Boot 3.5);
      `rest-assured.version` override removed with Boot 3.1 (its BOM manages 5.3.2)
- [x] Verified: not affected by the Spring Framework 6.1 `-parameters` change: the Boot Gradle plugin adds `-parameters`
      (`MethodParameters` present in the compiled mappers and controllers); all tests pass
- [x] `@MockBean` → `@MockitoBean` (23 occurrences in 9 test classes) as a separate commit after Boot 3.4; OpenRewrite
      `org.openrewrite.java.spring.boot4.ReplaceMockBeanAndSpyBean` (`boot4` package in rewrite-spring 6.36.1) through
      `migration/rewrite.gradle`; mocks on the fields of the superclass `TestWithCurrentUser` work
- [x] Spring Security 6.4/6.5: `shouldFilterAllDispatcherTypes(true)` deprecated for removal in 6.4 and removed (the
      default since 6.0); the request matchers in `WebSecurityConfig` raise no deprecation on 6.5
- [x] Startup warning `HandlerMappingIntrospector: Cache miss` from step 04 gone from Boot 3.1 (Spring Security 6.1.9)
- [x] `bootBuildImage` works from Boot 3.5 (image 558 MB); the container starts only with a writable SQLite path
      (`SPRING_DATASOURCE_URL`), see `MIGRATION.md`
- [x] Zero deprecation warnings on 3.5 (`-I migration/xlint.gradle`): only the `[unchecked]` warning from step 00

jjwt 0.11 → 0.12 moved to step 07: Boot 3.5 does not force it, and step 07 decides on `jjwt-jackson` anyway.

References: Spring Boot 3.1–3.5 release notes on the [Spring Boot wiki](https://github.com/spring-projects/spring-boot/wiki),
[DGS releases](https://github.com/Netflix/dgs-framework/releases),
[Flyway release notes](https://documentation.red-gate.com/fd/release-notes-for-flyway-engine-179732572.html),
[OpenRewrite Spring Boot 3.x recipes](https://docs.openrewrite.org/recipes/java/spring/boot3)

## Step 06: Java 17 → 21 (on Boot 3.5)

One commit per cause, in this order: Gradle 8 (still on JDK 17), DGS codegen, toolchain and CI on JDK 21, Mockito
agent; `./gradlew clean test spotlessCheck` passed after each, so problems of Gradle 8 never mixed with problems of
Java 21. Locally on Temurin 21.0.13.1, the same distribution as in CI. Details and results: "Step 06" in `MIGRATION.md`.

- [x] Gradle wrapper 7.6.6 → 8.14.9, the last 8.14.x: Gradle 7.6 supports Java 21 neither as a toolchain (needs 8.4+)
      nor to run on (needs 8.5+); Boot 3.5 accepts Gradle 8.4+. 8.14 rather than the minimum 8.5: its default JaCoCo
      0.8.13 supports Java 21 (no `jacoco.toolVersion` needed), and it already meets the Gradle requirement of step 07
- [x] Gradle warning from step 00 gone: Gradle 8 fails `spotlessJava`, whose `target project.fileTree(project.rootDir)`
      overlapped the `build/` outputs of other tasks; the target narrowed to `src/**/*.java`
- [x] `--warning-mode all` on Gradle 8.14: one warning left, the `Convention` type (removed in Gradle 9) used by DGS
      codegen 7.0.3, recorded for step 07. The expected `junit-platform-launcher` warning did not appear
- [x] DGS codegen 5.12.4 → 7.0.3 (moved from step 05): 5.12.4 used two APIs deprecated in Gradle 8. 7.0.3 is the last
      line whose runtime library `graphql-dgs-codegen-shared-core` requires Kotlin 1.9.25, the version of the Boot 3.5
      BOM; 8.x requires Kotlin 2.0–2.2, which the Boot BOM would downgrade. Generated code compared: public API of the
      types unchanged, `PageInfo` still mapped to the Relay class of graphql-java, `DgsConstants` gains `MUTATION_TYPE`
- [x] Toolchain and CI on JDK 21
- [x] Mockito as a `-javaagent` of the `test` task through a `CommandLineArgumentProvider` (Mockito documentation,
      section 0.3): the JEP 451 warning is gone; coverage unchanged, so the JaCoCo agent still works
- [x] Default charset UTF-8 since JDK 18 (JEP 400): checked, no change. `secret.getBytes()` in `DefaultJwtService`
      has no charset, but the secret is ASCII; the sources with Chinese text were already compiled as UTF-8 (the
      Gradle daemon runs with `-Dfile.encoding=UTF-8`). An explicit charset is in the backlog
- [x] Date/time formats (CLDR changes since JDK 20): do not apply, dates are formatted by Joda `ISODateTimeFormat`;
      contract tests pass without golden file changes
- [x] Libraries on Java 21: Lombok 1.18.46, Groovy 4 (rest-assured), jjwt 0.11.2, DGS 10.6.0, MyBatis 3.0.5,
      google-java-format 1.19.2 (`spotlessCheck` passes on JDK 21); no `new Locale(...)` or `new URL(...)` in `src`
- [x] `bootBuildImage`: Liberica JRE 21.0.13 (the buildpack reads the Java version from `MANIFEST.MF`), image 614 MB;
      the container starts with a writable SQLite path
- [x] No new language or framework features

References: [Gradle compatibility matrix](https://docs.gradle.org/current/userguide/compatibility.html),
[Gradle 8.0 upgrade guide](https://docs.gradle.org/8.14/userguide/upgrading_version_7.html),
[JDK 21 release notes](https://www.oracle.com/java/technologies/javase/21-relnote-issues.html),
[JEP 400](https://openjdk.org/jeps/400), [JEP 451](https://openjdk.org/jeps/451),
[Mockito: Java agent](https://javadoc.io/doc/org.mockito/mockito-core/latest/org.mockito/org/mockito/Mockito.html#0.3),
[DGS codegen releases](https://github.com/Netflix/dgs-codegen/releases)

## Step 07: Spring Boot 3.5 → 4.0

One commit per cause, in this order: jjwt (still on Boot 3.5, green), the Boot 4 bump with its dependencies (does not
compile, as the bump in step 04), test packages, Jackson 3, `HttpStatus` constant, DGS codegen. Target versions
checked on 2026-12-17.
Details and results: "Step 07" in `MIGRATION.md`.

- [x] jjwt 0.11.2 → 0.13.0 (the 0.12 API; moved from step 05) as the first commit, on Boot 3.5:
      `parserBuilder()` / `setSigningKey` / `parseClaimsJws` → `parser().verifyWith(...)` / `parseSignedClaims(...)`,
      the key from `Keys.hmacShaKeyFor` in `DefaultJwtService`; tokens still signed with HS512
- [x] Boot plugin 3.5.16 → 4.0.10 (last 4.0.x); Gradle 8.14.9 is enough (Gradle 9 waits for step 09)
- [x] `spring-boot-starter-web` → `spring-boot-starter-webmvc`, `flyway-core` → `spring-boot-starter-flyway` (without
      it no tables are created); test starters `spring-boot-starter-webmvc-test` and `spring-boot-starter-security-test`,
      which bring `spring-boot-starter-test` and `spring-security-test`; `spring-boot-jdbc-test` comes with the MyBatis
      test starter
- [x] DGS 10.6.0 → 11.1.0 (the last 11.x, built on Boot 4.0.0; graphql-java 25.1 of the Boot BOM checked with
      `dependencyInsight`), `mybatis-spring-boot-starter` and `-test` 3.0.5 → 4.0.1 (built on Boot 4.0.1)
- [x] rest-assured pinned explicitly to 6.3.0, the latest 6.x: the Boot 4 BOM no longer manages it; 6.x supports Spring
      Framework 7, 7.0 renames the artifacts (`json-path-gpath`)
- [x] Test annotations moved to the modular packages (`@WebMvcTest` in 8 classes, `@AutoConfigureTestDatabase` in 2,
      `ValidationAutoConfiguration` in 1; `@LocalServerPort` stays in `spring-boot-test`): OpenRewrite
      `org.openrewrite.java.spring.boot4.MigrateAutoconfigurePackages` (rewrite-spring 6.36.1) through
      `migration/rewrite.gradle`, imports only, 10 files in `src/test`
- [x] `junit-platform-launcher`: not added, 6.0.3 is already on the test runtime classpath (`dependencyInsight`)
- [x] `HttpStatus.UNPROCESSABLE_ENTITY` → `UNPROCESSABLE_CONTENT` in `CustomizeExceptionHandler` (4 places): deprecated
      in Spring Framework 7 after the rename of 422 in RFC 9110; own commit, status 422 unchanged
- [x] Jackson 3 (`tools.jackson`, renamed classes) in the three classes that use databind: `JacksonCustomizations`,
      `ErrorResourceSerializer` with `@JsonSerialize` on `ErrorResource`, and `GraphQlConfig` (injects the Jackson 2
      `ObjectMapper` and creates `MappingJackson2HttpMessageConverter`; Boot 4 has a `JsonMapper` bean instead, so
      `JacksonJsonHttpMessageConverter` on a copy without `UNWRAP_ROOT_VALUE`). `com.fasterxml.jackson.annotation.*`
      stays. The old classes still compile against the Jackson 2 that DGS 11 and `jjwt-jackson` bring, while Spring
      silently stops using them: dates, the 422 error shape and GraphQL requests change
- [x] `spring.jackson.deserialization.UNWRAP_ROOT_VALUE` still effective (wrapped request bodies accepted); two Jackson
      3 / Spring Framework 7 changes in error bodies accepted (`MIGRATION.md`); no `spring.jackson.use-jackson2-defaults`
- [x] DGS codegen 7.0.3 → 8.8.0 (from step 06), not 8.9.0: the `shared-core` of 8.9.0 requires Jackson 2.22.4, which the
      Boot 4.0.10 BOM downgrades to 2.21.8; 8.8.0 requires Jackson 2.18.3 and Kotlin 2.0.21 (BOM: 2.21.8, 2.2.21).
      Generated code compared: unchanged apart from a new `io.spring.graphql.Generated` annotation; the Gradle
      `Convention` warning gone. 8.9.0 waits for step 08
- [x] Spring Security 7: `requestMatchers(String)` uses `PathPatternRequestMatcher`; the access rules unchanged
      (`SecurityContractTest`), no new deprecations
- [x] `jjwt-jackson` and the test tools on Jackson 2 (`GoldenFiles`, `ContractNormalizer`) stay: DGS 11 keeps Jackson 2
      on the classpath anyway; the decision moves to step 08, where DGS 12 moves to Jackson 3 (Key decisions)
- [x] `spring-boot-properties-migrator` added for this step, nothing reported, then removed
- [x] `bootBuildImage` and the container start checked (Liberica JRE 21.0.13, 619 MB)
- [x] No `spring-boot-starter-classic` or Jackson 2 shim needed

References: [Spring Boot 4.0 Migration Guide](https://github.com/spring-projects/spring-boot/wiki/Spring-Boot-4.0-Migration-Guide),
[Spring Framework 7.0 Release Notes](https://github.com/spring-projects/spring-framework/wiki/Spring-Framework-7.0-Release-Notes),
[Spring Security 7 migration](https://docs.spring.io/spring-security/reference/migration/index.html),
[OpenRewrite: Spring Boot 4.0](https://docs.openrewrite.org/recipes/java/spring/boot4/upgradespringboot_4_0-community-edition),
[MyBatis Spring Boot Starter versions](https://mybatis.org/spring-boot-starter/mybatis-spring-boot-autoconfigure/)

## Step 08: Spring Boot 4.0 → chosen 4.x

Boot 4.0 loses OSS support on 2026-12-31, so by the time step 07 is done it will most likely be out of support:
step 07 is a pass-through on the way to 4.1 or 4.2, done first only because the 4.0 migration guide assumes 3.5 as the start.

Target: **Boot 4.2.1 through 4.1.3**, minor by minor as in step 05, the last patch of each minor as in step 07. 4.2
has OSS support until 2027-12-31 (4.1 until 2027-07-31), and DGS 12.2.0 is built on Boot 4.2.0. Risks: 4.2 is a new
minor (4.2.0 on 2026-11-19, 4.2.1 on 2026-12-17), and MyBatis 4.1.0 is built on Boot 4.1.0, with no release on 4.2
yet. If 4.2 causes problems, the step stays on 4.1.3. Versions checked on 2026-12-17 (4.2.1 on 2026-12-18).

One commit per cause, in this order: codegen (on Boot 4.0), the contract test tools on Jackson 3 (on Boot 4.0), Boot
4.1 (still with DGS 11.1), Boot 4.2 together with DGS 12, the `jjwt-jackson` decision, then the image and the docs.

- [x] Target logged in `MIGRATION.md` (Key decisions): 4.2.1 through 4.1.3, OSS support, DGS and MyBatis compatibility
- [x] Release notes of every minor up to the target read ("Upgrading from …" sections of 4.1 and 4.2)
- [x] Zero deprecation warnings before each minor bump; the 4.2 deprecations (`RestTemplate`/`TestRestTemplate`,
      `spring.mvc.pathmatch.matching-strategy`, `server.forward-headers-strategy`, `server.tomcat.*` redirect
      properties) are not used by the project (checked with grep)
- [x] Compatibility shims from 07 removed (none were needed)
- [x] DGS codegen 8.8.0 → 8.9.0 (moved from step 07). The Boot BOM does not solve the conflict: 4.1 and 4.2 still give
      Jackson 2.21.8, while the `graphql-dgs-codegen-shared-core` of 8.9.0 requires 2.22.4. The plugin adds
      `shared-core` to `implementation` only through its client convention (`ClientUtilsConventions`), and the
      generated code does not use it (no `com.netflix.graphql.dgs.client` imports). Switched off with
      `codegen { clientCoreConventionsEnabled = false }` in its own commit, the generated code compared, then 8.9.0
- [x] Boot 4.0.10 → 4.1.3 with `mybatis-spring-boot-starter` and `-test` 4.0.1 → 4.1.0 (Flyway 12.4, Spring Security 7.1);
      DGS stays on 11.1.0: the 4.1.3 BOM gives the same graphql-java (25.1), Spring GraphQL (2.0.7) and Spring
      Framework (7.0.11) as 4.0.10
- [x] Boot 4.1.3 → 4.2.1 and DGS 11.1.0 → 12.2.0 (built on Boot 4.2.0) in one commit (Spring Framework 7.1.1, Spring
      Security 7.2.1, Spring GraphQL 2.1.1, graphql-java 26.2, Flyway 12.11; SQLite is still part of `flyway-core`). DGS 12
      cannot come earlier: every 12.x requires json-path 3.0.0 (`Jackson3JsonProvider`, used by `Jackson3DgsJsonMapper`),
      and the BOM of Boot 4.0 and 4.1 downgrades it to 2.10.0 (`NoClassDefFoundError` at startup, tried with 12.0.1 on
      Boot 4.0.10); 4.2.0 is the first BOM with 3.0.0. Overriding `json-path.version` earlier was rejected (it would
      also move Spring HATEOAS and MockMvc to an untested json-path). DGS 11 is not kept on 4.2: it is built on
      graphql-java 25, the 4.2 BOM gives 26.1. DGS 12 uses Jackson 3 by default (`Jackson3DgsJsonMapper`); no `graphql-dgs-jackson2`
      and no `dgs.graphql.preferred-json-mapper` (compatibility shims)
- [x] Spring Framework 7.1 no longer sets `instance` of `ProblemDetail` to the request path (#35969): 3 golden files
      (the same as in step 07) lose `"instance"`, accepted on 2026-12-18 (`MIGRATION.md`); no `ErrorResponse.Interceptor`
- [x] `GraphQlHttpHandler` constructor deprecated for removal in Spring GraphQL 2.1: `GraphQlConfig` moves to
      `GraphQlHttpHandler.builder(...)`
- [x] Spring GraphQL 2.1 adds `spring.graphql.http.methods`, by default `POST` only: the contract tests do not cover
      `GET /graphql`, so it is checked by hand on Boot 4.0 and 4.2 in the quick runtime check. Checked on 4.1.3 and
      4.2.1: 405 with `Allow: POST` on both; the property has no effect, because the own `GraphQlHttpHandler` of
      `GraphQlConfig` replaces the bean of Boot that reads it (`MIGRATION.md`, backlog)
- [x] Decision on `jjwt-jackson` (moved from step 07) logged in `MIGRATION.md`: on Boot 4.2.1 with DGS 12 it is the
      only library that keeps Jackson 2 on the classpath (`dependencyInsight`). Kept as recorded debt (decided on
      2026-12-18), because jjwt has no Jackson 3 module and replacing the JSON library of token parsing is not forced
      by the bump; `jjwt-gson` or a custom Jackson 3 `Serializer` go to the modernization backlog
- [x] The contract test tools (`GoldenFiles`, `ContractNormalizer`, `ContractNormalizerTest`) moved to Jackson 3 on
      Boot 4.0, before the 4.1 bump: forced by Flyway 12 (Boot 4.1), which moves from Jackson 2 to Jackson 3, and
      `flyway-core` was the only source of Jackson 2 on the test compile classpath. OpenRewrite
      `org.openrewrite.java.jackson.UpgradeJackson_2_3` (`rewrite-jackson` 1.28.1, added to `migration/rewrite.gradle`,
      built on rewrite 8.88.0 like the rest of the script), `deepCopy().asObject()` by hand; golden files unchanged
      in record mode
- [x] `bootBuildImage` and the container start checked. In Boot 4.2 the default builder changes to
      `paketobuildpacks/ubuntu-resolute-builder` (the image changes), and the Spring Cloud Bindings of the Paketo
      buildpack break startup. A workaround (`BP_SPRING_CLOUD_BINDINGS_DISABLED=true` or the old builder) only with
      explicit approval and logged as debt; first check whether a newer buildpack has fixed it. Result: image 604 MB
      (stack `resolute.tiny`, Liberica JRE 21.0.13), the container starts, no bindings problem, no workaround

References: [Spring Boot 4.1 Release Notes](https://github.com/spring-projects/spring-boot/wiki/Spring-Boot-4.1-Release-Notes),
[Spring Boot 4.2 Release Notes](https://github.com/spring-projects/spring-boot/wiki/Spring-Boot-4.2-Release-Notes),
[Spring Framework 7.1 Release Notes](https://github.com/spring-projects/spring-framework/wiki/Spring-Framework-7.1-Release-Notes),
[DGS 12.0.0 release](https://github.com/Netflix/dgs-framework/releases/tag/v12.0.0),
[DGS 12.2.0 release](https://github.com/Netflix/dgs-framework/releases/tag/v12.2.0),
[DGS codegen 8.9.0 release](https://github.com/Netflix/dgs-codegen/releases/tag/v8.9.0)

## Step 09: Java 21 → 25 (on Boot 4.2.1)

One commit per cause, in this order: Gradle 9 and then Spotless with google-java-format (both still on JDK 21), the
toolchain and CI on JDK 25, native access of `sqlite-jdbc`. `./gradlew clean test spotlessCheck` passed after each.
Locally on Temurin 25.0.5.1, the same distribution as in CI. Details and results: "Step 09" in `MIGRATION.md`.

- [x] Gradle wrapper 8.14.9 → 9.9.4, the latest (9.1.0 is the first that supports Java 25 as a toolchain and to run
      on). Its default JaCoCo 0.8.15 supports Java 25 (0.8.14+ needed), so no `jacoco.toolVersion`
- [x] Spotless 6.25.0 → 8.12.0: 6.25.0 calls `Configuration.setVisible`, deprecated within Gradle 9.x (removed in 11)
- [x] google-java-format 1.19.2 → 1.36.1 (on JVM 25 Spotless needs 1.30.0+; 1.37.0 does not work with Spotless). The
      formatting is unchanged, so no `spotlessApply` commit
- [x] Toolchain and CI on JDK 25
- [x] Lombok still processed (annotation processing is off by default since JDK 23; Lombok is already an explicit
      `annotationProcessor`)
- [x] No `sun.misc.Unsafe` memory-access warnings (JDK 24, JEP 498) in the compiler output, the tests or at startup
- [x] Native access of `sqlite-jdbc` (JDK 24, JEP 472) granted in the tests, the `bootJar` manifest and the image
      (`BPE_APPEND_JAVA_TOOL_OPTIONS`); approved on 2026-12-18, recorded in Key decisions
- [x] Coverage totals moved with javac 25 (null check of the enclosing instance in inner class constructors,
      JDK-8164714); percentages unchanged
- [x] `bootBuildImage`: Liberica JRE 25.0.5, image 741 MB (the JRE layer grows 208 → 277 MB); the container starts
      without warnings
- [x] No new language or framework features

References: [Gradle compatibility matrix](https://docs.gradle.org/current/userguide/compatibility.html),
[Upgrading to Gradle 9.0](https://docs.gradle.org/current/userguide/upgrading_major_version_9.html),
[Upgrading within Gradle 9.x](https://docs.gradle.org/9.9.4/userguide/upgrading_version_9.html),
[Spotless Gradle changes](https://github.com/diffplug/spotless/blob/main/plugin-gradle/CHANGES.md),
[JDK 25 release notes](https://www.oracle.com/java/technologies/javase/25-relnote-issues.html),
[JEP 472](https://openjdk.org/jeps/472), [JEP 498](https://openjdk.org/jeps/498),
[JDK-8164714](https://bugs.openjdk.org/browse/JDK-8164714)

## Step 10: summary of the migration

Documentation only: no change in `src/main`, `build.gradle` or the tests. The final README template is kept outside
the repository. Details and results: "Step 10" in `MIGRATION.md`.

- [x] Full runtime measurement of the final migration state recorded into `migration/baseline/step-10/` and compared
      with step 00, known vulnerabilities included (see Baseline → Runtime baseline); the image built with
      `bootBuildImage` before the measurement, on a clean working tree
- [x] Known vulnerabilities compared on the same Trivy database: the boot jar of `step-00-baseline` built again (on
      JDK 11) and scanned on the same day as the final jar, because the counts in step 00 depend on the database of
      that day; both counts and the libraries whose findings are gone go to the README. Scope stated: libraries in the
      boot jar, not the image layers; findings left in the final jar listed with their fix version
- [x] Accepted API changes listed with `git diff step-01-contract-tests -- src/test/resources/contract/` and checked
      against "Accepted API changes" in `MIGRATION.md` (12 golden files, checked before the step)
- [x] `README.md` rewritten for the final state from the template, replacing the "About this project" section:
      before/after stack table, metrics against the step 00 runtime baseline, migration path with pull requests and
      releases, the most interesting `MIGRATION.md` entries, where Claude's suggestions were wrong or incomplete.
      "Modernization after the migration" left out until step 11
- [x] README "Results": line coverage only, with a note on the `@Generated` exclusions (Lombok, DGS codegen 8); the
      test count next to the `clean test` time (68 → 158 tests); image size "before" N/A with its reason; a row of
      known vulnerabilities (Critical / High) with the Trivy version and database date
- [x] README stack table from the resolved versions (`dependencies --configuration runtimeClasspath`), with a note on
      the Jackson 2 debt of `jjwt-jackson`
- [x] README "Getting started" commands run once as written, `docker run` with a writable SQLite path
      (`SPRING_DATASOURCE_URL`) and the image name used by `migration/measure.sh`
- [x] Original README moved to `docs/UPSTREAM_README.md` (in its own commit) and linked in the Credits section; its
      relative image paths fixed (`../`), the "(this project)" notes left out
- [x] Every link of the README (pull requests, tags, `MIGRATION.md` anchors, images) checked after the push

## Step M: Modernization (separate branches after step 10)

Starts only when step 10 is done. Source: the "Modernization backlog" in `MIGRATION.md`, collected during the
migration steps.

One pull request per topic, one commit per change (`[M] ...`). For every item: `./gradlew clean test spotlessCheck`
on JDK 25, the quick runtime check, and the contract tests pass without golden file changes (except M6, where the
change is the point and is accepted in `MIGRATION.md`). The full runtime measurement is done once, in step 11. The tag
`modernization` goes on `main` after the last merged pull request of the step.

### M1: closing the debts of the migration (`modernize/close-debts`)

Not modernization in the strict sense: these items close what the migration left behind and recorded. Kept apart from
M2–M8 in `MIGRATION.md` and in the README.

- [x] `sqlite-jdbc` managed by the Boot BOM (3.53.4.0 in Boot 4.2.1) instead of the version 3.36.0.3 declared in
      `build.gradle`, which overrides it: a version declared on a dependency wins over the dependency management
      ([plugin docs](https://docs.spring.io/dependency-management-plugin/docs/current/reference/html/#dependency-management-configuration-bom-import-override-dependency-management)).
      Fixes CVE-2023-32697 ([GHSA-6phf-6h5g-97j2](https://github.com/advisories/GHSA-6phf-6h5g-97j2)), the only
      High of Trivy in the final jar. Release notes from 3.36 to 3.53 read, dates above all (`DateTimeHandler`).
      Checked: `dependencyInsight` shows the BOM version, Flyway on SQLite, native access (JEP 472) still granted,
      Trivy `rootfs` on the boot jar 0 Critical / 0 High
- [x] Jackson 2 off the runtime classpath: `jjwt-jackson` replaced with an own Jackson 3 `Serializer`/`Deserializer`
      for jjwt, or with `jjwt-gson`. The choice and its reason go to `MIGRATION.md`. Tokens checked to keep their
      format; `dependencyInsight --dependency jackson-databind` shows no `com.fasterxml.jackson.core`. The entry in
      Debts is closed
- [x] Explicit charset for the JWT secret in `DefaultJwtService` (`secret.getBytes()` uses the default charset)
- [x] `spring-boot-starter-hateoas` removed: nothing in `src` uses it, and it brings `spring-plugin-core` 4.2.0-RC1
- [x] The generated default user removed: "Using generated security password" no longer in the startup log, the
      security rules unchanged (contract tests of `rest/security`)

### M2: Joda-Time → `java.time` (`modernize/java-time`)

Joda-Time's own site asks its users to move to `java.time`, and Jackson 3 supports `java.time` without an extra
module.

- [x] Checked first whether an OpenRewrite recipe in `rewrite-migrate-java` covers Joda-Time and how much of it; if
      used, one recipe per commit through `migration/rewrite.gradle`, the result reviewed
- [x] Domain, DTOs and datafetchers (`Article`, `Comment`, `ArticleData`, `CommentData`, `ArticleDatafetcher`,
      `CommentDatafetcher`, `CommentReadService`, the query services) and the tests that build dates
- [x] JSON format of dates unchanged: always 3 fraction digits and `Z` (Joda's `ISODateTimeFormat.dateTime()` in UTC).
      `Instant.toString()` and the default Jackson format use `DateTimeFormatter.ISO_INSTANT`, which writes 0, 3, 6 or
      9 fraction digits as needed: a whole second loses the fraction (`...:00Z`), and `Instant.now()` on JDK 25 has
      microseconds (6 digits). One shared formatter with a fixed `.SSS` in UTC, used by Jackson, the datafetchers and
      the tests, covered by a unit test with a whole second and a value with microseconds: the contract tests catch
      a whole second only about once in 1000 dates
- [x] MyBatis: `DateTimeHandler` replaced by a `java.time` handler, or by the built-in JSR-310 handlers if they store
      and read the same value on SQLite in UTC (checked)
- [x] The GraphQL cursor (`DateTimeCursor`) keeps its format
- [x] No `org.joda` in `src` and in the runtime classpath; `joda-time` removed from `build.gradle`

### M3: records for request params (`modernize/records`)

- [x] OpenRewrite `LombokValueToRecord` checked first: it converts only classes with `@Value`, and none of the
      `*Param` classes has it (they use `@Getter` with constructors). The only class it converts is the read DTO
      `ArticleFavoriteCount`, which MyBatis builds through `<constructor>`, so the XML stays as it is
- [x] The 6 `*Param` classes as records: `NewArticleParam`, `UpdateArticleParam`, `RegisterParam`, `UpdateUserParam`,
      and `LoginParam` and `NewCommentParam` (package-private, in `UsersApi` and `CommentsApi`). `@JsonRootName`, Bean
      Validation and the custom constraints (`DuplicatedArticleConstraint`, …) on the record components; callers use
      the record accessors (`title()` instead of `getTitle()`)
- [x] Default values: `UpdateArticleParam` and `UpdateUserParam` (`@Builder.Default`) default to `""`, a record
      component of a field missing from the JSON is `null`. Checked that every reader treats `null` like `""`
- [x] The Lombok builders are used only by the GraphQL mutations (`ArticleMutation`, `UserMutation`), not by tests:
      `@Builder` kept on the record (Lombok supports it, but not `@Builder.Default`) or replaced by the canonical
      constructor
- [x] Validation errors (422) unchanged in the contract tests
- [x] Read DTOs (`ArticleData` and the others) stay classes: MyBatis maps them through setters and nested result maps,
      and records would mean rewriting the XML mappings with no change a reader would see. The exception is
      `ArticleFavoriteCount`, built through `<constructor>`: converted by `LombokValueToRecord` in its own commit,
      followed by `spotlessApply`

### M4: modern Java syntax (`modernize/modern-java`)

- [x] OpenRewrite recipes checked first: `UseMapOf`, `ReplaceStreamCollectWithToList`, `UseTextBlocks`,
      `SwitchCaseReturnsToSwitchExpression` (`rewrite-migrate-java` 3.41.0) and `InstanceOfPatternMatch`
      (`rewrite-static-analysis`, a dependency of it) are on the classpath of `migration/rewrite.gradle`. One recipe
      per commit, the result reviewed, `spotlessApply` in its own commit
- [x] `Map.of` instead of double-brace initialization (`UseMapOf`): 14 places in `src/main` (the `*Api` controllers,
      `CustomizeExceptionHandler`, the `localContext` of `ArticleDatafetcher` and `CommentDatafetcher`) and the API
      tests. `Map.of` rejects `null` and is unmodifiable: every map in `src/main` has one key and a non-null value, so
      the JSON stays the same. Each anonymous `HashMap` subclass, which also held a reference to its controller, goes.
      The recipe left the `HashMap` return types (fixed by hand) and also rewrote the plain `put` calls of
      `ContractTestBase` (left out: not double-brace, and its builders must accept `null`)
- [x] `Collectors.toList()` → `Stream.toList()` (`ReplaceStreamCollectWithToList` with `convertToList: true`, set in a
      local `rewrite.yml` that is not committed, since `-Drewrite.activeRecipe` takes no options): 15 places in
      `src/main`, 1 in the tests. `Stream.toList()` returns an unmodifiable list; checked that no caller changes one
      (the `remove` and `Collections.reverse` in the query services work on lists from MyBatis)
- [x] `GraphQLCustomizeExceptionHandler`: the `instanceof` chain with a cast replaced by hand with a `switch` with type
      patterns ([JEP 441](https://openjdk.org/jeps/441)), the only place in `src/main` where a pattern makes the code
      clearer; GraphQL errors unchanged in the contract tests. No `case null`: `getException()` is non-null
      (`@NullMarked` in graphql-java 26)
- [x] `!isPresent()` → `isEmpty()` (`OptionalNotPresentToIsEmpty`): 4 places in `src/main` (the 3 duplicate
      validators and `MyBatisUserRepository`)
- [x] `Optional.get()` without a check → `orElseThrow()` by hand: 12 places in the `*Api` controllers and
      `RelationMutation`. `orElseThrow()` without an argument throws the same `NoSuchElementException`, so the
      behaviour stays the same and the code says that a missing value is an error. A meaningful exception (e.g.
      `ResourceNotFoundException`, 404 instead of 500) would change the API and belongs to M6. The `get()` calls
      after `isPresent()` (`ProfileApi`, `UsersApi`, `UserMutation`) stay
- [x] Optional, test code only: a switch expression in `ContractNormalizer` (by hand:
      `SwitchCaseReturnsToSwitchExpression` makes no change, because the `"comments"` case has more than a `return`)
      and text blocks for the multi-line JSON literals in `ContractNormalizerTest` (`UseTextBlocks`, its line
      continuations removed by hand, since the test parses the JSON); the one-line literals stay
- [x] Not done: text blocks for the GraphQL queries of the contract tests. 7 golden files of GraphQL errors hold the
      `locations` (line, column) of the query, so other whitespace or line breaks would change them. Also not done:
      `Arrays.asList` → `List.of` in the tests (50 calls in 19 files, no gain in clarity, and `List.of` rejects
      `null`, so every place would need a check)

### M7: container image in CI (`modernize/image-test`)

The only optional item taken up before step 11 (M5, M6 and M8 moved after it, see After the summary: follow-ups).

- [x] An `imageTest` suite of the [JVM Test Suite plugin](https://docs.gradle.org/current/userguide/jvm_test_suite_plugin.html)
      (`src/imageTest/java`) with its own dependencies: `testcontainers-junit-jupiter` (Testcontainers 2.0.5 from the
      Boot BOM; modules renamed in 2.0) and `rest-assured`. JUnit in the version of the Boot BOM
      (`dependencyManagement.importedProperties`): without a version `useJUnitJupiter()` declares Gradle's own, which
      wins over the BOM. The `imageTest` task depends on `bootBuildImage`, gets the image name from
      `bootBuildImage.imageName` when it runs (a `CommandLineArgumentProvider`: `systemProperty` passes a provider's
      `toString()`) and is never up to date, since the image is rebuilt on every run. It is not attached to `check`, so
      `./gradlew clean test` and `check` still need no Docker
- [x] A smoke test with a Testcontainers `GenericContainer` on that image, started with
      `SPRING_DATASOURCE_URL=jdbc:sqlite:/tmp/dev.db` as in the README (the default file is not writable for the
      non-root user of the image) and waiting for `GET /tags`:
      - `GET /tags` → 200: Flyway, SQLite and its native library work in the image
      - register → 201, then `GET /user` with the token → 200: writes to the database, JWT, the security filter
      - `POST /graphql` with `{ tags }` → 200: the DGS adapter
      - the container log has `Started RealWorldApplication` and no `WARNING: A restricted method` or `WARN` lines:
        the JEP 472 flag of step 09, checked by hand until now, checked by the test. Any other warning is narrowed
        down and explained, not silenced (none found)
      - request bodies as JSON text: the suite has no JSON mapper for REST Assured to serialize a `Map`
- [x] CI: a second job `image-test` in `.github/workflows/gradle.yml` (`needs: build`, `ubuntu-latest`, which has
      Docker, JDK 25, Gradle cache) running `./gradlew imageTest`. The Paketo builder is pulled on every run; caching
      it is out of scope. `image-test` is a required status check of `main`
- [x] Checked: `./gradlew clean test spotlessCheck` green without Docker with the same test count (161);
      `./gradlew imageTest` green locally (Docker Desktop, 4 tests) and in CI; no golden file changed

The `Dockerfile` next to `bootBuildImage` moved after step 11 (see After the summary: follow-ups).

### Decided not to do

- **Virtual threads:** no measurable effect without a load test (the project has none, see Key decisions in
  `MIGRATION.md`), and SQLite allows one writer at a time. JDK 24 removed pinning on `synchronized`
  ([JEP 491](https://openjdk.org/jeps/491)), so it is no longer a risk, but not a reason either. Recorded in Key
  decisions in `MIGRATION.md`.

The optional items M5, M6 and M8 moved after step 11 (see After the summary: follow-ups). The backlog items listed in
neither place stay in the backlog and are marked as not done in step 11.

References: [Joda-Time](https://www.joda.org/joda-time/), [JEP 491](https://openjdk.org/jeps/491),
[Testcontainers for Java](https://java.testcontainers.org/)

## Step 11: summary of the modernization

Documentation only: no change in `src`, `build.gradle` or the tests. Measured on the state tagged `modernization`.
Details and results: "Step 11" in `MIGRATION.md`.

- [x] Full runtime measurement recorded into `migration/baseline/step-11/` with `migration/measure.sh` and compared
      with step 10 and step 00; the image built with `bootBuildImage --imageName spring-boot-realworld-example-app`
      before the measurement, on a clean working tree; line coverage from `./gradlew test jacocoTestReport`
- [x] Known vulnerabilities compared on the same Trivy database: the boot jar of `step-00-baseline` built again (on
      JDK 11) and scanned on the same day as the final jar, as in step 10
- [x] `git diff step-10-migration-summary -- src/test/resources/contract/` empty: no golden file changed in step M
- [x] README "Results": three columns, before (step 00), after the migration (step 10), after the modernization
      (step 11); the notes adjusted (the `sqlite-jdbc` finding closed in M1)
- [x] README stack table: the "After" column shows the current state, from the resolved versions; rows for the date
      library (Joda-Time → `java.time`) and `sqlite-jdbc`; the note on `jjwt-jackson` shortened to its fix
- [x] README "Modernization after the migration" from the template: only what was done (M1–M4, M7), one line each with
      its effect and pull request; one line on the follow-ups not done
- [x] README "Migration path": rows for step M (pull requests #16–#21, tag `modernization`) and step 11; "Getting
      started" with `./gradlew imageTest`; "How I worked with AI" with one example from step M
- [x] Backlog items that were neither done nor moved to the follow-ups marked as not done in `MIGRATION.md`
- [ ] README commands run once as written; every link of the README checked after the push

## After the summary: follow-ups

Optional, after step 11 is merged and tagged, in this order as far as time allows. Each item is a pull request with
the rules of step M and updates the README with what it changed. Not part of the comparison with steps 00 and 10:
the reference point is the state measured in step 11.

- [ ] **Multi-stage `Dockerfile` next to `bootBuildImage`** (`modernize/dockerfile`): the same jar as in step 11
      built in a second way, so only the way of building differs. Layered with
      `java -Djarmode=tools extract`
      ([Spring Boot: Dockerfiles](https://docs.spring.io/spring-boot/reference/packaging/container-images/dockerfiles.html)),
      a non-root user, `--enable-native-access=ALL-UNNAMED` in the entry point (unless the extracted jar keeps
      `Enable-Native-Access` in its manifest) and a writable database directory. The same smoke test runs on both
      images (a second task with the other image name, a parallel CI job). A short comparison (image size split into
      base and application layers, build time in CI, what each way leaves to maintain) and the choice of the way the
      README documents go to Key decisions in `MIGRATION.md`; if the `Dockerfile` wins, the README and CI switch to it
      in the same pull request
- [ ] **M5: JVM options:** AOT cache ([JEP 483](https://openjdk.org/jeps/483), [514](https://openjdk.org/jeps/514),
      [515](https://openjdk.org/jeps/515)) and compact object headers ([JEP 519](https://openjdk.org/jeps/519)) for the
      image the README documents. Startup and memory measured before and after with the method from `MIGRATION.md`.
      JVM options cannot go into the jar manifest, so the effect applies to the image and the documented command, not
      to a plain `java -jar`
- [ ] **M6: one API bug fix through the contract procedure**, e.g. the `ClassCastException` of GraphQL
      `Comment.article`: the golden file changes and the change is recorded in "Accepted API changes"
- [ ] **M8: larger items:** Netflix DGS → Spring for GraphQL (the GraphQL adapter rewritten, about 9 golden files of
      GraphQL errors change, and the GraphQL layer has no tests other than the contract tests); contract tests
      independent of the test order
