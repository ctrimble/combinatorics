# Project site

The project site at https://ctrimble.github.io/combinatorics/, built with
[Astro Starlight](https://starlight.astro.build/). The
[Project site workflow](../.github/workflows/site.yml) builds it with the
library's Javadoc under `/apidocs/`, and deploys it to GitHub Pages on pushes to
`develop`.

## Working on it

Needs Node 22.23 or later.

```sh
cd site
npm install
npm run dev        # http://localhost:4321/combinatorics/
npm run build      # into site/dist
```

Pages are in `src/content/docs`, as Markdown or MDX. Each order has a page under
`src/content/docs/orders/`.

## Order examples

The sequences and the supported or rejected setups on the order pages come from
the library itself, through `scripts/orders.jsh`, which writes
`src/data/orders.json`. After changing an order, rebuild the library and
regenerate them from the repository root:

```sh
./mvnw -pl combinatorics -am compile
cd site && npm run examples
```

The workflow regenerates them on every build, and warns if the committed file is
out of date. `ReadmeOrdersTest` in the library fails the build until it is
regenerated, and checks that the README's order tables match the tables in
`src/content/docs/orders/index.mdx` and the support that `orders.json` shows.

## Order tables and claims

What every order supports and claims is written down once, in `SupportModel` in the library's test sources, from
the enum Javadoc and the order pages. The library's tests check the library against it, and it generates the order
tables in the repository's README and in `src/content/docs/orders/index.mdx` (between the `Generated from
SupportModel` markers), and `src/data/order-claims.json`. After changing an order or its documented claims, update
`SupportModel` and regenerate them from the repository root:

```sh
./mvnw -q -pl combinatorics -am test-compile
java -cp combinatorics/target/test-classes:combinatorics/target/classes com.xiantrimble.combinatorics.SupportModelDocs
```

`ReadmeOrdersTest` fails the build until they are regenerated, and checks that the examples in `orders.json` are
supported exactly where the model says.

## Benchmark settings

The JMH settings that the Performance sections name come from the annotations of the benchmark classes, through
`BenchmarkDocs` in the library's test sources, which writes `src/data/benchmarks.json`; the pages show them with the
`BenchmarkSettings` component. After changing a cited benchmark's annotations, regenerate it from the repository root:

```sh
./mvnw -q -pl combinatorics test-compile dependency:build-classpath -Dmdep.includeScope=test -Dmdep.outputFile=target/test-classpath.txt
java -cp "combinatorics/target/test-classes:combinatorics/target/classes:$(cat combinatorics/target/test-classpath.txt)" com.xiantrimble.combinatorics.BenchmarkDocs
```

`BenchmarkDocsTest` fails the build until it is regenerated.

## Code samples

Every `java` code block in the pages and in the repository's README runs in the library's build, in
`DocSamplesTest`, through `scripts/DocSamples.java`. The blocks of a page run in order in one JShell, with the
library, `java.util`, `java.util.stream` and `java.math` imported. A comment after a statement that gives a number or
a list of arrays, such as `// 6` or `// [1, 2], [1, 3]`, is checked against its value, as is a list of arrays on the
line above a statement and an exception on the line below it; the script's Javadoc has the details. To run them by
hand, from the repository root after building the library:

```sh
java --class-path combinatorics/target/classes site/scripts/DocSamples.java      # add -v to see what they print
```

## Link previews

Each page's preview title and description come from its frontmatter. The preview image and the Apple touch icon,
`public/og.png` and `public/apple-touch-icon.png`, are drawn by `scripts/share-image.mjs` in the site's colours, with
the first permutations of `orders.json` in Steinhaus–Johnson–Trotter order. The text is set in Inter and DejaVu Sans
Mono, so install both before redrawing them:

```sh
cd site && npm run share-image
```

The image tags themselves are in the `head` setting of `astro.config.mjs`.

## Javadoc locally

```sh
./mvnw -pl combinatorics -am compile javadoc:javadoc
cp -R combinatorics/target/reports/apidocs site/public/apidocs
```

`site/public/apidocs` is ignored by git.
