# Full runtime measurement

- Date: 2026-12-18 23:13
- Commit: 04a2787
- JDK: OpenJDK Runtime Environment Temurin-25.0.5.1+2 (build 25.0.5.1+2-LTS)
- Gradle: 9.9.4
- Method: "Measuring method" in MIGRATION.md

## Tests

- `./gradlew clean test`: median 41.3 s (runs: 44.3 41.3 40.4 s, after one warm-up)
- Tests: 158, skipped 0, failures 0, errors 0

## Boot jar

- `build/libs/realworld-spring-boot-migration-0.0.1-SNAPSHOT.jar`: 59.8 MiB (62680741 bytes)

## Startup (fresh dev.db, default JVM settings)

- "Started … in": median 3.345 s (runs: 3.364 3.345 3.338 s, after one warm-up)
- "… running for": median 3.681 s (runs: 3.704 3.674 3.681 s)
- Log of the first start: `startup-first.log`

## Memory after startup (last start, after `GC.run`)

- Heap (`GC.heap_info`):

```
garbage-first heap   total reserved 8347648K, committed 90112K, used 30103K [0x0000000602800000, 0x0000000800000000)
 region size 4096K, 1 young (4096K), 0 survivors (0K)
```

- Working set: 256 MiB
- JVM flags: `vm-flags.txt`

## Container image

- `spring-boot-realworld-example-app`: 707 MiB, created 1980-01-01T00:00:01Z
- Check that the image was built from this commit; note the builder used by `bootBuildImage`

## Known vulnerabilities (Critical, High)

- Critical: 0
- High: 1
- List: `trivy.txt`
- Trivy and its database:

```
Version: 0.77.0
Vulnerability DB:
  Version: 2
  UpdatedAt: 2026-12-18 19:11:35.278705825 +0000 UTC
  NextUpdate: 2026-12-19 19:11:35.278705177 +0000 UTC
  DownloadedAt: 2026-12-18 21:25:53.534478 +0000 UTC
Java DB:
  Version: 1
  UpdatedAt: 2026-12-18 01:05:16.35370485 +0000 UTC
  NextUpdate: 2026-12-21 01:05:16.353704239 +0000 UTC
  DownloadedAt: 2026-12-18 21:26:18.9827533 +0000 UTC
```

### Step 00 jar, scanned again for the comparison

- Jar: tag `step-00-baseline` (`ed28119`), `./gradlew clean bootJar` on Temurin 11.0.33.1 and Gradle 7.4;
  72277315 bytes, the same size as in step 00
- Scanned on 2026-12-18 with the same Trivy and the same databases as above (`--skip-db-update
  --skip-java-db-update`), with the options of `migration/measure.sh`
- Critical: 21
- High: 69
- List: `trivy-step-00-rescan.txt`; the same 90 findings as in `migration/baseline/step-00/trivy.txt` (database of
  2026-12-11)