# RealWorld API: Spring Boot migration (Java 11 + Boot 2.6 → Java 25 + Boot 4.x)

[![CI](https://github.com/ArtemGoya/realworld-spring-boot-migration/actions/workflows/gradle.yml/badge.svg)](https://github.com/ArtemGoya/realworld-spring-boot-migration/actions/workflows/gradle.yml)

> Based on [gothinkster/spring-boot-realworld-example-app](https://github.com/gothinkster/spring-boot-realworld-example-app)
> by Aisensiy and contributors (MIT License). Original README: [docs/UPSTREAM_README.md](docs/UPSTREAM_README.md).

## About this project

This repository takes a complete Spring Boot API (REST + GraphQL, MyBatis, Spring Security with JWT, Flyway, SQLite)
and migrates it step by step from **Java 11 + Spring Boot 2.6.3** to **Java 25 + Spring Boot 4.x**, the way the upgrade
of a production service would be done:

- one version change per step, never the JDK and Spring Boot together,
- every step is a pull request that is merged to `main` only with a green build and is released as a tag,
- the API contract is protected by contract tests of every REST endpoint and GraphQL operation (from step 01),
  written against the original stack before the first version change and run in CI on every commit,
- every problem, its root cause and its fix are recorded in the migration log,
- [Claude Code](https://code.claude.com/docs) works as an assistant within explicit rules ([CLAUDE.md](CLAUDE.md)):
  it proposes the plan of each step and writes larger changes and the documentation on my request; I approve,
  carry out the steps and review every change.

| | Start | Now | Target |
| --- | --- | --- | --- |
| Java | 11 | 25 | 25 |
| Spring Boot | 2.6.3 | 4.2.1 | 4.2 |

**Status:** step 09 (Java 21 → 25 on Spring Boot 4.2.1: Gradle 9.9, Spotless 8 with google-java-format 1.36,
native access of the SQLite driver declared for JDK 25) done, the last step that changes code; the API is guarded by
83 contract tests (step 01, golden files in `src/test/resources/contract/`; every accepted change is listed in the
migration log); next: step 10 (summary of the migration). Plan and status:
[MIGRATION-PLAN.md](MIGRATION-PLAN.md).
Log: [MIGRATION.md](MIGRATION.md).

To run the current state you need the JDK version from the "Now" column: `./gradlew bootRun`, then
`curl http://localhost:8080/tags`.
