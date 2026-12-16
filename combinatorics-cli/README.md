# comb: the combinatorics command line tool

`comb` prints the combinations or permutations of a set of elements. It is a
command line front end for the Java Combinatorics Library in this repository,
compiled to a native executable with GraalVM.

```console
$ comb combination -k 2 red green blue
red	green
red	blue
green	blue
```

The documentation for `comb` (options, output formats, orders, exit codes,
downloads and building from source) is kept in one place, the site page
[The comb command](https://ctrimble.github.io/combinatorics/cli/). Its source
is [site/src/content/docs/cli.md](../site/src/content/docs/cli.md); edit that
file to change the documentation. `comb --help` prints a summary.

## License

Apache License 2.0. See [LICENSE](../LICENSE).
