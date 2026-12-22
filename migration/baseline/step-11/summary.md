# Full runtime measurement

- Date: 2026-12-22 14:12
- Commit: 826c3ff
- JDK: OpenJDK Runtime Environment Temurin-25.0.5.1+2 (build 25.0.5.1+2-LTS)
- Gradle: 9.9.4
- Method: "Measuring method" in MIGRATION.md

## Tests

- `./gradlew clean test`: median 37.3 s (runs: 37.2 37.7 37.3 s, after one warm-up)
- Tests: 161, skipped 0, failures 0, errors 0

## Boot jar

- `build/libs/realworld-spring-boot-migration-0.0.1-SNAPSHOT.jar`: 58.8 MiB (61663122 bytes)

## Startup (fresh dev.db, default JVM settings)

- "Started … in": median 3.358 s (runs: 3.309 3.358 3.37 s, after one warm-up)
- "… running for": median 3.695 s (runs: 3.649 3.695 3.707 s)
- Log of the first start: `startup-first.log`

## Memory after startup (last start, after `GC.run`)

- Heap (`GC.heap_info`):

```
garbage-first heap   total reserved 8347648K, committed 110592K, used 30063K [0x0000000602800000, 0x0000000800000000)
 region size 4096K, 1 young (4096K), 0 survivors (0K)
```

- Working set: 272 MiB
- JVM flags: `vm-flags.txt`

## Container image

- `spring-boot-realworld-example-app`: 705 MiB, created 1980-01-01T00:00:01Z
- Check that the image was built from this commit; note the builder used by `bootBuildImage`

## Known vulnerabilities (Critical, High)

- Critical: 0
- High: 0
- List: `trivy.txt`
- Trivy and its database:

```
Version: 0.77.0
Vulnerability DB:
  Version: 2
  UpdatedAt: 2026-12-22 07:12:42.902602096 +0000 UTC
  NextUpdate: 2026-12-23 07:12:42.902601946 +0000 UTC
  DownloadedAt: 2026-12-22 13:15:32.207249 +0000 UTC
Java DB:
  Version: 1
  UpdatedAt: 2026-12-22 00:59:44.124189951 +0000 UTC
  NextUpdate: 2026-12-25 00:59:44.124189761 +0000 UTC
  DownloadedAt: 2026-12-22 13:15:57.9869546 +0000 UTC
```

