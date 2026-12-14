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
mvn -pl combinatorics -am compile
cd site && npm run examples
```

The workflow regenerates them on every build, and warns if the committed file is
out of date.

## Javadoc locally

```sh
mvn -pl combinatorics -am compile javadoc:javadoc
cp -R combinatorics/target/reports/apidocs site/public/apidocs
```

`site/public/apidocs` is ignored by git.
