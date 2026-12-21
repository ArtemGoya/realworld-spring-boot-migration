# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Overview

Based on [gothinkster/spring-boot-realworld-example-app](https://github.com/gothinkster/spring-boot-realworld-example-app), migrated step by step from **Java 11 + Spring Boot 2.6.3** to **Java 25 + Spring Boot 4.x**.

- Migration plan, step status and the checklists to run before and after every step: `MIGRATION-PLAN.md`
- Migration log (what broke, why, how it was fixed) and modernization backlog: `MIGRATION.md`

Backend for the [RealWorld](https://github.com/gothinkster/realworld) spec (a Medium-style blogging API), built with Spring Boot + MyBatis and exposing **both REST and GraphQL** over the same domain. The API root is `http://localhost:8080` (no `/api` prefix).

Baseline stack (relevant when upgrading): Java 11, Spring Boot 2.6.3, Gradle 7.4 wrapper, Netflix DGS 4.9.21 (+ DGS codegen 5.0.6), MyBatis starter 2.2.2, jjwt 0.11.2, Joda-Time, SQLite, Flyway, Lombok (via the `annotationProcessor` configuration), `javax.*` servlet/validation APIs, Spring Security via `WebSecurityConfigurerAdapter`.

## Roles

- Before changing any file, present a plan: which files change, what changes, and why (with a link to the migration
  guide or release notes). Edit files only after the developer approves the plan.
- Stay within the approved plan. If more changes turn out to be needed, stop and present the update first.
- Division of work: Claude proposes the plan of each step, the developer approves it. Small code changes (the fix of
  one problem, even when Claude found the cause) are the developer's; larger ones (mechanical changes across many
  files, e.g. `javax` → `jakarta`, `@MockBean` → `@MockitoBean`, reformatting after a google-java-format bump, the
  skeleton of the contract tests) are Claude's on request. The developer carries out the steps; Claude helps and
  guards the plan and the rules. Documentation is kept up to date by Claude on request.
- Do not edit, create or delete files unless explicitly asked for that specific change.
- Never commit, push, merge or tag: the developer does all of it.
- You may run checks on request: build and tests (including the contract tests), `git status` / `diff` / `log`,
  the dependency tree, starting the application, the quick runtime check and the full runtime measurement on a fresh
  database (see Baseline → Runtime baseline in `MIGRATION-PLAN.md`), and showing the differences against the
  previous measurement (none for step 00).
  Do not write to `migration/baseline/` and do not update golden files in `src/test/resources/contract/`:
  that is the developer's job.
- Review plans against the official migration guides and the code, and point out what is missing.
- When something fails, explain the root cause and point to the documentation.
- Guard the migration rules below: when a change or a proposal breaks one, say so clearly.

## Commands

Use `./gradlew` from Bash or `gradlew.bat` from PowerShell.

Gradle runs on the JDK of the current step (`JAVA_HOME`), the same distribution as in CI. When a build fails, first check which JDK Gradle ran on (`./gradlew --version`). On a newer JDK the build can fail for reasons unrelated to the step, e.g. google-java-format needs a version that supports that JDK (step 02: `IllegalAccessError` on JDK 17, fixed with Spotless 6.25.0).

```
./gradlew bootRun                                   # run on :8080 (smoke test: curl http://localhost:8080/tags)
./gradlew test                                      # all tests
./gradlew clean test                                # what CI runs; clean also deletes ./dev.db
./gradlew test --tests io.spring.api.ArticleApiTest                      # one class
./gradlew test --tests "io.spring.api.ArticleApiTest.should_read_article_success"  # one method
./gradlew test --tests 'io.spring.contract.*'      # contract tests only (from step 01); fails on its own, see Tests
./gradlew test jacocoTestReport                     # coverage (from step 01): build/reports/jacoco/test/html/index.html
./gradlew spotlessCheck                             # format check (google-java-format); also part of `check`
./gradlew spotlessApply                             # format fix
./gradlew generateJava                              # regenerate GraphQL types from schema (runs before compileJava)
./gradlew dependencies --configuration runtimeClasspath   # dependency tree
./gradlew bootBuildImage --imageName spring-boot-realworld-example-app
```

Test reports: `build/test-results/test/*.xml`, `build/reports/tests/test/index.html`.

## Architecture

Package root `io.spring`, layered DDD-style with CQRS (separate write and read models):

- `core` — domain entities (`Article`, `User`, `Comment`, `ArticleFavorite`, `FollowRelation`) and repository **interfaces**, plus `JwtService` interface and `AuthorizationService` (static ownership checks like `canWriteArticle`).
- `application` — the use-case layer.
  - **Write side**: command services (`article/ArticleCommandService`, `user/UserService`) taking `*Param` objects validated with custom Bean Validation constraints (`DuplicatedArticleConstraint`, `DuplicatedEmailConstraint`, …).
  - **Read side**: `*QueryService` classes return DTOs from `application/data` (`ArticleData`, `ProfileData`, …), assembled from MyBatis read services and enriched per current user (`fillExtraInfo`: favorited/following flags). Two pagination styles: offset (`Page`, used by REST) and cursor (`CursorPageParameter`/`CursorPager`, used by GraphQL).
- `infrastructure`
  - `repository/MyBatis*Repository` implement the `core` repository interfaces on top of `mybatis/mapper/*Mapper` (write model).
  - `mybatis/readservice/*` are MyBatis interfaces for the read model, mapping straight to DTOs.
  - SQL lives in XML: `src/main/resources/mapper/*.xml` (one per mapper/read service interface; `TransferData.xml` holds shared result maps). Dates are `java.time.Instant`, mapped by the built-in MyBatis `InstantTypeHandler`; `sqlite-jdbc` stores them as `INTEGER` milliseconds (its default `date_class`).
  - `service/DefaultJwtService` implements JWT signing (`jwt.secret`, `jwt.sessionTime` in `application.properties`).
- `api` — REST adapter (Spring MVC `*Api` controllers). Current user arrives via `@AuthenticationPrincipal User`. Errors are thrown as exceptions in `api/exception` and mapped by `CustomizeExceptionHandler` (validation errors → 422); the error body is written by `ErrorResourceSerializer`.
- JSON format: request bodies are unwrapped from a root object (`@JsonRootName` on the param classes + `spring.jackson.deserialization.UNWRAP_ROOT_VALUE=true`); responses are wrapped by hand in the controllers (`put("article", ...)`); `Instant` is serialized by `io.spring.JacksonCustomizations` with `io.spring.InstantFormatter` (always 3 fraction digits, UTC), which the GraphQL datafetchers use too. **Any change to the JSON format, of requests or responses, is a breaking change.**
- `api/security` — `WebSecurityConfig` (stateless, CSRF off, CORS `*`, route permit rules) and `JwtTokenFilter`, which reads `Authorization: Token <jwt>` and puts the domain `User` in the `SecurityContext` as principal.
- `graphql` — DGS adapter (`*Datafetcher` for queries/child fields, `*Mutation` for mutations). Schema: `src/main/resources/schema/schema.graphqls`; generated types (`io.spring.graphql.types.*`, `DgsConstants`) are produced into `build/generated` by `generateJava` — don't edit or hand-write them. `/graphql` is `permitAll` in security config; resolvers enforce auth themselves via `SecurityUtil.getCurrentUser()` and throw `graphql/exception/AuthenticationException`. Mutations return a payload with `localContext(entity)` that child datafetchers use to resolve the actual data.

REST and GraphQL must stay thin adapters over the same `application`/`core` services — business logic belongs there, not in controllers or datafetchers.

## Database

- SQLite file `dev.db` in the project root for `bootRun`; schema created by Flyway from `src/main/resources/db/migration` (add new `V<n>__*.sql` files rather than editing `V1`).
- The `test` profile (`src/main/resources/application-test.properties`) uses in-memory SQLite.
- MyBatis is configured with `map-underscore-to-camel-case`.

## Tests

- **API tests** (`src/test/java/io/spring/api`): `@WebMvcTest(XApi.class)` + `@Import({WebSecurityConfig.class, JacksonCustomizations.class})`, extend `TestWithCurrentUser` (mocks `UserRepository`, `UserReadService`, `JwtService`; fixture token is `"token"`), all services mocked with `@MockBean`, requests written with RestAssured MockMvc (`RestAssuredMockMvc.mockMvc(mvc)`).
- **Persistence/query tests**: extend `infrastructure/DbTestBase` (`@MybatisTest`, `test` profile, real in-memory SQLite, `@AutoConfigureTestDatabase(replace = NONE)`) and `@Import` the concrete repositories/query services under test.
- There are no GraphQL-layer tests.
- **Contract tests** (from step 01): `io.spring.contract`, full application over real HTTP, responses compared with
  golden files in `src/test/resources/contract/` (see Baseline in `MIGRATION-PLAN.md`).
  Run them as part of the whole suite, also to record golden files (`CONTRACT_RECORD=true ./gradlew cleanTest test`):
  run on their own (`--tests 'io.spring.contract.*'` or a subpackage), most of them fail with `Illegal access: this
  web application instance has been stopped already. Could not load [mapper/]`. `MybatisProperties` keeps its
  `ResourcePatternResolver` in a static field, which captures the thread context class loader of its first use; in a
  contract test that is the web app class loader of the first embedded Tomcat, stopped once its context closes. In the
  whole suite a test without Tomcat comes first. Known since step 07, also on step 06 (backlog in `MIGRATION.md`).

## Migration rules

- One step = one branch `migrate/<step-id>-<short-name>`, named as in the Status table of `MIGRATION-PLAN.md`.
  Never bump the JDK and Spring Boot in the same step.
- Never delete or disable tests (`@Disabled`, excludes, `assumeTrue`) and never change an assertion without recording
  in `MIGRATION.md` which behaviour changed and why.
- Never update a golden file of the contract tests in a migration step without recording the API change in
  `MIGRATION.md` and explicit approval.
- No workarounds instead of fixes (downgrading a dependency, `--add-opens`, compatibility shims such as
  `spring-boot-starter-classic`, `spring-boot-jackson2`, `spring.jackson.use-jackson2-defaults`) without explicit
  approval. Every approved workaround is logged in `MIGRATION.md` as debt.
- Migration steps make only the changes the version bump forces or prepares for (as listed in the step's
  checklist). No refactoring beyond that and no new
  language or framework features: add the idea to the "Modernization backlog" in `MIGRATION.md`. Modernization
  happens on a separate branch after the full migration.
- `./gradlew clean test spotlessCheck` must pass on the step's JDK, locally and in CI, before a step is closed.
- Every non-obvious change is justified in the commit message or in `MIGRATION.md`, with a link to the relevant
  migration guide or release notes section.
- At the close of every step, `README.md` reflects the current state (required JDK, Spring Boot version, step status).
- Commit messages: imperative mood, prefixed with the step id, lowercase after the prefix, e.g.
  `[04] replace javax.validation with jakarta.validation`.
