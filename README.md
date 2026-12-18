# RealWorld API: Spring Boot migration (Java 11 + Boot 2.6 → Java 25 + Boot 4.x)

[![CI](https://github.com/ArtemGoya/realworld-spring-boot-migration/actions/workflows/gradle.yml/badge.svg)](https://github.com/ArtemGoya/realworld-spring-boot-migration/actions/workflows/gradle.yml)

> Based on [gothinkster/spring-boot-realworld-example-app](https://github.com/gothinkster/spring-boot-realworld-example-app)
> by Aisensiy and contributors (MIT License). The original README is kept below.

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

---

*Original README:*

# ![RealWorld Example App using Kotlin and Spring](example-logo.png)

> ### Spring boot + MyBatis codebase containing real world examples (CRUD, auth, advanced patterns, etc) that adheres to the [RealWorld](https://github.com/gothinkster/realworld-example-apps) spec and API.

This codebase was created to demonstrate a fully fledged full-stack application built with Spring boot + Mybatis including CRUD operations, authentication, routing, pagination, and more.

For more information on how to this works with other frontends/backends, head over to the [RealWorld](https://github.com/gothinkster/realworld) repo.

# *NEW* GraphQL Support  

Following some DDD principles. REST or GraphQL is just a kind of adapter. And the domain layer will be consistent all the time. So this repository implement GraphQL and REST at the same time.

The GraphQL schema is https://github.com/gothinkster/spring-boot-realworld-example-app/blob/master/src/main/resources/schema/schema.graphqls and the visualization looks like below.

![](graphql-schema.png)

And this implementation is using [dgs-framework](https://github.com/Netflix/dgs-framework) which is a quite new java graphql server framework.
# How it works

The application uses Spring Boot (Web, Mybatis).

* Use the idea of Domain Driven Design to separate the business term and infrastructure term.
* Use MyBatis to implement the [Data Mapper](https://martinfowler.com/eaaCatalog/dataMapper.html) pattern for persistence.
* Use [CQRS](https://martinfowler.com/bliki/CQRS.html) pattern to separate the read model and write model.

And the code is organized as this:

1. `api` is the web layer implemented by Spring MVC
2. `core` is the business model including entities and services
3. `application` is the high-level services for querying the data transfer objects
4. `infrastructure`  contains all the implementation classes as the technique details

# Security

Integration with Spring Security and add other filter for jwt token process.

The secret key is stored in `application.properties`.

# Database

It uses a ~~H2 in-memory database~~ sqlite database (for easy local test without losing test data after every restart), can be changed easily in the `application.properties` for any other database.

# Getting started

> **Note (this project):** the current step needs Java 25 (see "About this project" above).

You'll need Java 11 installed.

    ./gradlew bootRun

To test that it works, open a browser tab at http://localhost:8080/tags .  
Alternatively, you can run

    curl http://localhost:8080/tags

# Try it out with [Docker](https://www.docker.com/)

> **Note (this project):** the image runs as a non-root user that cannot write `dev.db` in its working directory; start
> it with a writable SQLite path, e.g. `docker run -p 8081:8080 -e SPRING_DATASOURCE_URL=jdbc:sqlite:/tmp/dev.db
> spring-boot-realworld-example-app`. See [MIGRATION.md](MIGRATION.md).

You'll need Docker installed.
	
    ./gradlew bootBuildImage --imageName spring-boot-realworld-example-app
    docker run -p 8081:8080 spring-boot-realworld-example-app

# Try it out with a RealWorld frontend

The entry point address of the backend API is at http://localhost:8080, **not** http://localhost:8080/api as some of the frontend documentation suggests.

# Run test

The repository contains a lot of test cases to cover both api test and repository test.

    ./gradlew test

# Code format

Use spotless for code format.

    ./gradlew spotlessJavaApply

# Help

Please fork and PR to improve the project.
