# RealWorld API: Spring Boot 2.6 → 4.2 migration

[![CI](https://github.com/ArtemGoya/realworld-spring-boot-migration/actions/workflows/gradle.yml/badge.svg)](https://github.com/ArtemGoya/realworld-spring-boot-migration/actions/workflows/gradle.yml)
![Java](https://img.shields.io/badge/Java-25-blue) ![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.2.1-brightgreen)

A step-by-step migration of a complete Spring Boot API (REST + GraphQL, MyBatis, Spring Security with JWT, Flyway)
from **Java 11 + Spring Boot 2.6.3** to **Java 25 + Spring Boot 4.2.1**, with every change to the
API contract detected by contract tests, logged and approved, followed by a modernization of the code (`java.time`,
records, modern Java syntax) and a test of the container image in CI.

> Based on [gothinkster/spring-boot-realworld-example-app](https://github.com/gothinkster/spring-boot-realworld-example-app)
> (MIT). See [Credits](#credits).

## Before and after

"After" is the current state, after the migration and the modernization.

| | Before | After |
| --- | --- | --- |
| Java | 11 | 25 |
| Spring Boot | 2.6.3 | 4.2.1 |
| Spring Framework | 5.3.15 | 7.1.1 |
| Spring Security | 5.6.1 (`WebSecurityConfigurerAdapter`) | 7.2.1 (`SecurityFilterChain`, lambda DSL) |
| Java EE / Jakarta EE | `javax.*` (Java EE 8), Tomcat 9.0 | `jakarta.*` (Jakarta EE 11), Tomcat 11.0 |
| Jackson | 2.13 | 3.1 (1) |
| GraphQL | Netflix DGS 4.9.21, graphql-java 17.3 | Netflix DGS 12.2.0 on Spring for GraphQL 2.1, graphql-java 26.2 |
| MyBatis Spring Boot Starter | 2.2.2 | 4.1.0 |
| Flyway | 8.0.5 | 12.11.0 |
| jjwt | 0.11.2 (Jackson) | 0.13.0 (Gson) |
| Date and time | Joda-Time 2.10.13 | `java.time` |
| SQLite JDBC driver | 3.36.0.3 | 3.53.4.0 |
| Gradle | 7.4 | 9.9.4 |

(1) At the end of the migration Jackson 2 stayed on the runtime classpath only for `jjwt-jackson`, because jjwt has
no Jackson 3 module; removed in the modernization by switching to `jjwt-gson`
([MIGRATION.md](MIGRATION.md#m1-closing-the-debts-of-the-migration)).

## Results

Measured on the same laptop, the same way, in step 00 (coverage: step 01), after the last migration step (step 10)
and after the modernization (step 11) ([method](MIGRATION.md#measuring-method-runtime-baseline), raw data in
[`migration/baseline/`](migration/baseline)). Indicative numbers, default JVM settings.

| Metric | Before | After the migration | After the modernization |
| --- | --- | --- | --- |
| Tests (passed / skipped) | 68 / 0 | 158 / 0 (83 of them contract tests) | 161 / 0, plus 4 on the container image (6) |
| Line coverage (JaCoCo) | 91.2 % | 92.4 % (2) | 92.8 % (2) |
| `./gradlew clean test` time | 21.5 s | 41.3 s (3) | 37.3 s (3) |
| Application startup time | 4.35 s | 3.35 s | 3.36 s |
| Live heap after startup | 21.1 MiB | 29.4 MiB | 29.4 MiB |
| Working set after startup | 185 MiB | 256 MiB | 272 MiB |
| Boot jar size | 68.9 MiB | 59.8 MiB | 58.8 MiB |
| Container image size | N/A (4) | 707 MiB | 705 MiB |
| Known vulnerabilities in dependencies, Critical / High (5) | 21 / 69 | 0 / 1 | 0 / 0 |
| Golden files of the API contract changed | – | 12 of 85, [each one accepted and explained](MIGRATION.md#accepted-api-changes) | none more |

(2) The rise does not come from new tests: newer Lombok and DGS codegen mark their code `@Generated`, and JaCoCo leaves
it out; the modernization removed code (the own MyBatis date handler, double-brace maps).

(3) More tests: every contract test class starts the whole application on its own database.

(4) The Spring Boot 2.6 Gradle plugin cannot talk to a current Docker Engine; images are built from step 05 on.

(5) Trivy 0.77.0, libraries in the boot jar (not the OS or JRE layers of the image). "Before" and "After the
modernization" scanned on the same day with the database of 2026-12-22, "After the migration" with the database of
2026-12-18; the step 00 jar gives the same 90 findings with the databases of 2026-12-11, 2026-12-18 and 2026-12-22.
Gone with the migration: the findings of Tomcat 9, Spring Framework 5.3, Spring Security 5.6, Jackson 2.13 and
graphql-java 17, among others. Left after it: one High in `sqlite-jdbc` 3.36.0.3, whose version declared in
`build.gradle` overrode the one of the Spring Boot BOM, so no upgrade moved it; fixed in the modernization by letting
the BOM manage it ([MIGRATION.md](MIGRATION.md#m1-closing-the-debts-of-the-migration)).

(6) `./gradlew imageTest` builds the image with `bootBuildImage`, starts it with Testcontainers and checks REST,
GraphQL and a startup log without warnings; a required CI job.

## Migration path

Each migration step was one pull request, merged to `main` with a green build and released as a tag; the
modernization was one pull request per topic. The JDK and Spring Boot were never upgraded in the same step.

| Step | Change | Pull request | Release |
| --- | --- | --- | --- |
| 00 | Preparation, CI, runtime baseline | [#1](https://github.com/ArtemGoya/realworld-spring-boot-migration/pull/1) | [step-00-baseline](https://github.com/ArtemGoya/realworld-spring-boot-migration/releases/tag/step-00-baseline) |
| 01 | Contract tests of the REST and GraphQL API | [#3](https://github.com/ArtemGoya/realworld-spring-boot-migration/pull/3) | [step-01-contract-tests](https://github.com/ArtemGoya/realworld-spring-boot-migration/releases/tag/step-01-contract-tests) |
| 02 | Java 11 → 17 | [#5](https://github.com/ArtemGoya/realworld-spring-boot-migration/pull/5) | [step-02-java17](https://github.com/ArtemGoya/realworld-spring-boot-migration/releases/tag/step-02-java17) |
| 03 | Spring Boot 2.6 → 2.7, Spring Security 5.8 (prepares Boot 3) | [#6](https://github.com/ArtemGoya/realworld-spring-boot-migration/pull/6) | [step-03-boot2.7](https://github.com/ArtemGoya/realworld-spring-boot-migration/releases/tag/step-03-boot2.7) |
| 04 | Spring Boot 2.7 → 3.0 (Jakarta EE, Spring Security 6) | [#7](https://github.com/ArtemGoya/realworld-spring-boot-migration/pull/7) | [step-04-boot3.0](https://github.com/ArtemGoya/realworld-spring-boot-migration/releases/tag/step-04-boot3.0) |
| 05 | Spring Boot 3.0 → 3.5, minor by minor (DGS 6 → 10) | [#8](https://github.com/ArtemGoya/realworld-spring-boot-migration/pull/8) | [step-05-boot3.5](https://github.com/ArtemGoya/realworld-spring-boot-migration/releases/tag/step-05-boot3.5) |
| 06 | Java 17 → 21 (Gradle 8) | [#9](https://github.com/ArtemGoya/realworld-spring-boot-migration/pull/9) | [step-06-java21](https://github.com/ArtemGoya/realworld-spring-boot-migration/releases/tag/step-06-java21) |
| 07 | Spring Boot 3.5 → 4.0 (modular starters, Jackson 3) | [#10](https://github.com/ArtemGoya/realworld-spring-boot-migration/pull/10) | [step-07-boot4.0](https://github.com/ArtemGoya/realworld-spring-boot-migration/releases/tag/step-07-boot4.0) |
| 08 | Spring Boot 4.0 → 4.2 through 4.1 (DGS 12) | [#11](https://github.com/ArtemGoya/realworld-spring-boot-migration/pull/11) | [step-08-boot4.2](https://github.com/ArtemGoya/realworld-spring-boot-migration/releases/tag/step-08-boot4.2) |
| 09 | Java 21 → 25 (Gradle 9) | [#13](https://github.com/ArtemGoya/realworld-spring-boot-migration/pull/13) | [step-09-java25](https://github.com/ArtemGoya/realworld-spring-boot-migration/releases/tag/step-09-java25) |
| 10 | Summary of the migration (documentation only) | [#14](https://github.com/ArtemGoya/realworld-spring-boot-migration/pull/14) | [step-10-migration-summary](https://github.com/ArtemGoya/realworld-spring-boot-migration/releases/tag/step-10-migration-summary) |
| M | Modernization, one pull request per topic ([below](#modernization-after-the-migration)) | [#16](https://github.com/ArtemGoya/realworld-spring-boot-migration/pull/16)–[#21](https://github.com/ArtemGoya/realworld-spring-boot-migration/pull/21) | tag [modernization](https://github.com/ArtemGoya/realworld-spring-boot-migration/tree/modernization) |
| 11 | Summary of the modernization (documentation only) | [#22](https://github.com/ArtemGoya/realworld-spring-boot-migration/pull/22) | [step-11-modernization-summary](https://github.com/ArtemGoya/realworld-spring-boot-migration/releases/tag/step-11-modernization-summary) |

Plan: [MIGRATION-PLAN.md](MIGRATION-PLAN.md) · Full log with every problem, decision and debt:
[MIGRATION.md](MIGRATION.md)

## Most interesting problems

- **Silent behaviour change after a major library upgrade.** After the move to Spring Boot 4 the code still compiled,
  because Jackson 2 stayed on the classpath through other libraries, but Spring used only Jackson 3 and silently
  ignored the Jackson 2 modules and serializers: dates and the 422 error body changed. The tests caught it, not the
  compiler; the three classes moved to Jackson 3.
  [Details](MIGRATION.md#step-07-spring-boot-3516--4010)
- **Transitive dependency conflict with the Spring Boot BOM.** DGS 12 did not start on Spring Boot 4.0
  (`NoClassDefFoundError`): it needs json-path 3, and the Boot BOM downgraded it to 2.10. Instead of overriding the BOM,
  the order of the step changed: DGS 12 came together with Spring Boot 4.2, the first BOM with json-path 3.
  [Details](MIGRATION.md#step-08-spring-boot-4010--421-through-413)
- **Security configuration rewritten without changing the access rules.** `WebSecurityConfigurerAdapter` was replaced
  by a `SecurityFilterChain` on Spring Boot 2.7, before Boot 3 removes it. With `authorizeHttpRequests`, 403
  responses lost their JSON body, because the error page now went through the access rules too; contract tests of
  the security rules caught it. [Details](MIGRATION.md#step-03-spring-boot-263--2718)
- **Framework defaults changing the API's error responses.** Spring Framework 6 and 7 changed the bodies of some
  error responses (RFC 9457 `ProblemDetail`, then its `type` and `instance` fields). Each change failed a contract
  test and was accepted explicitly, with its reason, instead of being hidden by overriding the framework.
  [Details](MIGRATION.md#accepted-api-changes)

## How the API contract was protected

Before the first version change, 83 contract tests recorded the responses of all 19 REST endpoints and all 18 GraphQL
operations, including errors, as golden files (`src/test/resources/contract/`). They call the running application
over HTTP, check the format of tokens and timestamps, and run in CI on every commit. A golden file could change only
with a logged and approved decision: 12 of 85 changed, 11 of them error responses; the twelfth is `GET /articles/`
with a trailing slash, which Spring Framework 6 no longer matches (200 → 404).

## Modernization after the migration

After the migration, on separate branches, one pull request per topic; the contract tests passed without golden file
changes. [Details](MIGRATION.md#step-m-modernization)

- **Debts of the migration closed** ([#16](https://github.com/ArtemGoya/realworld-spring-boot-migration/pull/16)):
  `sqlite-jdbc` managed by the Spring Boot BOM (the last High finding of Trivy gone), Jackson 2 off the classpath
  (`jjwt-gson`), the unused HATEOAS starter and the generated default user removed.
- **Joda-Time → `java.time`** ([#17](https://github.com/ArtemGoya/realworld-spring-boot-migration/pull/17)):
  `Instant` in the domain, DTOs and MyBatis, one formatter for the dates of the API (always 3 fraction digits, UTC).
  The own MyBatis date handler, which shared one `Calendar` between threads, replaced by the built-in one.
- **Records for request params** ([#18](https://github.com/ArtemGoya/realworld-spring-boot-migration/pull/18)): 6
  `*Param` classes with Bean Validation and custom constraints, the same 422 errors.
- **Modern Java syntax** ([#19](https://github.com/ArtemGoya/realworld-spring-boot-migration/pull/19)): `Map.of`,
  `Stream.toList()`, `orElseThrow()`, a `switch` with type patterns; OpenRewrite recipes where they fit, one per
  commit, their output reviewed (one did not compile).
- **Container image tested in CI** ([#20](https://github.com/ArtemGoya/realworld-spring-boot-migration/pull/20)): the
  image built by `bootBuildImage` is started with Testcontainers and checked in a required CI job.

Not done, [planned as follow-ups](MIGRATION-PLAN.md#after-the-summary-follow-ups): a `Dockerfile` compared with
`bootBuildImage`, AOT cache, one API bug fix through the contract procedure, Spring for GraphQL instead of DGS.

## How I worked with AI

I carried out every step; [Claude Code](https://code.claude.com/docs) worked in the repository as an assistant within
explicit rules. Claude (chat) helped with the initial research and the first draft of the migration plan; Claude Code
reviewed that plan, analysed each step against the migration guides and the code, helped during the migration and
wrote the documentation on my request.

- **Rules:** [CLAUDE.md](CLAUDE.md) defines the roles and the migration rules: one version change per step, no
  disabled or deleted tests, no workarounds without a logged decision.
- **Plan:** Claude proposed the plan of each step, checked against the official migration guides and the code; I
  approved or changed it.
- **Code:** small changes written by me, larger mechanical ones by Claude on my request; the whole diff of every step
  reviewed first by me, then with Claude.
- **During a step:** Claude explained failing builds and tests, pointed to the documentation, and guarded the plan
  and the rules.
- **After a step:** Claude ran the checks; the build and the contract tests decided.

Where the assistant was wrong or incomplete, and how it was caught (every step in [MIGRATION.md](MIGRATION.md) lists
these):

- **Compatibility checked by the wrong criterion:** it paired library versions by the Spring Boot version they were
  built on instead of by their actual dependencies (DGS and graphql-java in step 05, DGS 12 and json-path in step 08).
  Caught by `dependencyInsight` and by the application failing to start.
- **Incomplete impact analysis:** the Jackson 3 plan missed one configuration class that still used the Jackson 2
  `ObjectMapper` (step 07). Caught by the first test run.
- **"The newest version" without checking its consumer:** it proposed a google-java-format release that the Spotless
  plugin cannot run (step 09). Caught by the build; the last supported version was used.
- **An assumption recorded as a fact:** in the summary of the migration it recorded `sqlite-jdbc` as not managed by
  the Spring Boot BOM, without checking `dependencyInsight` (step 10). The version declared in `build.gradle` had won
  over the BOM since step 00, so `sqlite-jdbc` 3.36.0.3, with the last High finding of Trivy, outlived every Spring
  Boot upgrade. Caught while planning the modernization; fixed by removing the version.

## Getting started

Requires Java 25.

```bash
./gradlew bootRun                 # http://localhost:8080/tags
./gradlew test                    # tests, including the contract tests
./gradlew imageTest               # builds the image and runs its smoke test (needs Docker)
./gradlew bootBuildImage --imageName spring-boot-realworld-example-app
docker run -p 8081:8080 -e SPRING_DATASOURCE_URL=jdbc:sqlite:/tmp/dev.db spring-boot-realworld-example-app
```

The image runs as a non-root user that cannot write the default SQLite file, hence the database path. The API root is
`http://localhost:8080` (no `/api` prefix). GraphQL: `POST /graphql`, schema in
`src/main/resources/schema/schema.graphqls`.

## Architecture

Unchanged from the original project: DDD-inspired layers (`api`, `core`, `application`, `infrastructure`), CQRS with
separate read and write models, MyBatis as a data mapper, REST and GraphQL as two adapters over the same domain.

## Credits

Original application: [gothinkster/spring-boot-realworld-example-app](https://github.com/gothinkster/spring-boot-realworld-example-app)
by Aisensiy and contributors, implementing the [RealWorld](https://github.com/gothinkster/realworld) spec.
Original README: [docs/UPSTREAM_README.md](docs/UPSTREAM_README.md).

## License

MIT. See [LICENSE](LICENSE) (original copyright notice retained).
