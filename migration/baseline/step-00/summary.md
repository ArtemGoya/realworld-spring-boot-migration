# Full runtime measurement

- Date: 2026-12-11 22:57
- Commit: 94ca881
- JDK: OpenJDK Runtime Environment Temurin-11.0.33.1+1 (build 11.0.33.1+1)
- Gradle: 7.4
- Method: "Measuring method" in MIGRATION.md

## Tests

- `./gradlew clean test`: median 21.5 s (runs: 22.0 21.5 21.1 s, after one warm-up)
- Tests: 68, skipped 0, failures 0, errors 0

## Boot jar

- `build/libs/realworld-spring-boot-migration-0.0.1-SNAPSHOT.jar`: 68.9 MiB (72277315 bytes)

## Startup (fresh dev.db, default JVM settings)

- "Started … in": median 4.352 s (runs: 4.359 4.317 4.352 s, after one warm-up)
- "… running for": median 4.816 s (runs: 4.824 4.796 4.816 s)
- Log of the first start: `startup-first.log`

## Memory after startup (last start, after `GC.run`)

- Heap (`GC.heap_info`):

```
 garbage-first heap   total 110592K, used 21642K [0x0000000602800000, 0x0000000800000000)
  region size 2048K, 1 young (2048K), 0 survivors (0K)
 Metaspace       used 68419K, capacity 70435K, committed 70524K, reserved 1110016K
  class space    used 8257K, capacity 9083K, committed 9164K, reserved 1048576K
```

- Working set: 185 MiB
- JVM flags: `vm-flags.txt`

## Container image

- N/A (no image `spring-boot-realworld-example-app`)

## Known vulnerabilities (Critical, High)

- Critical: 21
- High: 69
- List: `trivy.txt`
- Trivy and its database:

```
Version: 0.77.0
Vulnerability DB:
  Version: 2
  UpdatedAt: 2026-12-11 19:05:46.652929043 +0000 UTC
  NextUpdate: 2026-12-12 19:05:46.652928652 +0000 UTC
  DownloadedAt: 2026-12-11 21:17:36.0843156 +0000 UTC
Java DB:
  Version: 1
  UpdatedAt: 2026-12-11 01:00:42.701453356 +0000 UTC
  NextUpdate: 2026-12-14 01:00:42.701452735 +0000 UTC
  DownloadedAt: 2026-12-11 21:18:02.431541 +0000 UTC
```

