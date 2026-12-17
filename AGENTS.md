# Combinatorics Repository Agent Guide

## Project Structure
- **Parent POM**: `/pom.xml` (controls build, dependencies, and plugins)
- **Core Library**: `/combinatorics/` (main library code)
- **CLI Tool**: `/combinatorics-cli/` (command-line interface)
- **Docs site**: `/site/` (Astro project, published to GitHub Pages by `.github/workflows/site.yml`)
- **Build System**: Maven 3.9.12, run through the Maven wrapper (`./mvnw`), with Java 17+.
The enforcer rule fails the build on any Maven older than 3.9.12, so use `./mvnw`
rather than an older `mvn` on the PATH.

## Key Commands
- Build project: `./mvnw clean install`
- Build as CI does: `./mvnw clean install -Pci`
- Run tests: `./mvnw test`
- Format POM and Java sources: `./mvnw format`
- Run one test: `./mvnw -pl combinatorics test -Dtest=DomainTest#equalDomainsHaveEqualHashCodes`
- Run the CLI smoke test: `combinatorics-cli/smoke-test.sh java -jar combinatorics-cli/target/comb.jar`
- Build the docs site (not `mvn site`): `cd site && npm ci && npm run build`; the
Javadoc it links to comes from `./mvnw -pl combinatorics -am compile javadoc:javadoc`
- Run benchmarks (JMH options and a name pattern go after `Main`):
  ```
  ./mvnw -q -pl combinatorics test-compile dependency:build-classpath -Dmdep.includeScope=test -Dmdep.outputFile=target/test-classpath.txt
  java -cp "combinatorics/target/test-classes:combinatorics/target/classes:$(cat combinatorics/target/test-classpath.txt)" org.openjdk.jmh.Main PermutationRankBenchmark
  ```

## Formatting
- After editing `pom.xml` files or Java sources, run `./mvnw format` to apply the
project's formatting. `mvn format` runs the `format` lifecycle phase, which invokes
the `tidy-maven-plugin` (POM structure), the `impsort-maven-plugin` (import order)
and the `rewrite-maven-plugin` (the OpenRewrite recipe in `rewrite.yml`: Javadoc
alignment and indentation) to normalize formatting.
- Do not hand-format POM or Java files; add valid content and let `./mvnw format`
produce the correct formatting, then run `./mvnw format` before committing.
- CI runs `./mvnw clean install -Pci`. The `ci` profile adds three checks that fail
the build when `./mvnw format` would change something:
  - `tidy:check` at `validate`: POM structure
  - `impsort:check` at `validate`: import order
  - `rewrite:dryRunNoFork` with `failOnDryRunResults` at `process-test-classes`:
    the OpenRewrite recipe
- CI builds on JDK 17, 21 and 25, and runs the CLI smoke test on each.

## Releasing
- Releases are cut from `v*` tags by `.github/workflows/release.yml`: set the POM
version to the release version (no `-SNAPSHOT`) and `project.build.outputTimestamp`
in `/pom.xml` to the release date, commit, tag the commit `v<version>` and push the tag. The workflow builds the native executables, publishes the library
to Maven Central with `./mvnw deploy -Prelease`, and creates a GitHub Release with
the executables and `comb.jar` attached. The CLI is not published to Maven Central.
- `./mvnw deploy -Prelease -DskipUpload=true` builds and signs the Central bundle
under `target/central-publishing` without uploading it (signing needs `MAVEN_GPG_KEY`
and `MAVEN_GPG_PASSPHRASE`).
- After a release, set the next `-SNAPSHOT` version.

## Branch Guidelines
- Branch from `develop` and make logical commits for each group of changes
- Keep history linear: rebase onto `develop` rather than merging it in
- `develop` is the only long-lived branch; there is no `master`

## Important Notes
- This is a multi-module Maven project with core library and CLI modules
- The CLI tool is built as an executable jar using maven-shade-plugin
- The core library has no runtime dependencies
- Tests use JUnit 5; parameterized test classes use `@ParameterizedClass`
- Benchmarks are JMH classes named `*Benchmark` in the library's test sources
- `SupportModel` in the library's test sources states what every order supports and claims; the
order tests are driven by it, so a new order needs an entry there. It generates the README and site
order tables and `site/src/data/order-claims.json`; regenerate them with
`./mvnw -q -pl combinatorics -am test-compile` and then
`java -cp combinatorics/target/test-classes:combinatorics/target/classes com.xiantrimble.combinatorics.SupportModelDocs`
(see `site/README.md`)
- `BenchmarkDocs` in the library's test sources writes the JMH settings of the benchmarks the site cites to
`site/src/data/benchmarks.json`, from their annotations; after changing a cited benchmark's annotations, build the test
classpath as for the benchmarks above and run `com.xiantrimble.combinatorics.BenchmarkDocs` instead of `org.openjdk.jmh.Main`
- CI runs on GitHub Actions (`.github/workflows`)
