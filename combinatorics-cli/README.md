# comb: the combinatorics command line tool

`comb` prints the combinations or permutations of a set of elements. It is a
command line front end for the Java Combinatorics Library in this repository,
compiled to a native executable with GraalVM, so it starts in a few
milliseconds and needs no JVM.

```console
$ comb permutation a b c
a	b	c
a	c	b
b	a	c
b	c	a
c	a	b
c	b	a

$ comb combination -k 2 red green blue
red	green
red	blue
green	blue
```

## Usage

```
comb [-hjnrV] [-d=DELIM] [-k=K] [-m=N] [-o=ORDER] TYPE [ELEMENT...]
```

| Argument or option        | Meaning                                                                         |
|---------------------------|---------------------------------------------------------------------------------|
| `TYPE`                    | `combination` (or `c`) or `permutation` (or `p`).                               |
| `ELEMENT...`              | The elements. With none, elements are read from standard input, one per line.  |
| `-k`, `--size=K`          | Number of elements in each result. Defaults to all of the elements.             |
| `-r`, `--repeat`          | Let every element appear any number of times in a result, up to K.              |
| `-m`, `--max-repeat=N`    | Let every element appear up to N times in a result, however often it was given. |
| `-o`, `--order=ORDER`     | The order of the results. Default: `lexicographic`. See [Orders](#orders).      |
| `-d`, `--delimiter=DELIM` | Text between elements in plain output. Default: a tab. Accepts `\t`, `\n`, `\0` and `\\`. |
| `-j`, `--json`            | Print each result as a JSON array of strings, one per line.                     |
| `-n`, `--count`           | Print only the number of results.                                               |
| `-h`, `--help`            | Show help.                                                                      |
| `-V`, `--version`         | Show the version.                                                               |

### Output

By default each result is one line, with its elements separated by a tab. Tabs
rarely appear inside elements, and most Unix tools split on them easily:

```sh
comb c -k 2 a b c | cut -f2                      # second element of each result
comb c -k 2 a b c | awk -F'\t' '{print $2, $1}'
comb p -k 2 a b c | while IFS=$'\t' read -r x y; do echo "$x -> $y"; done
comb c -k 2 -d , a b c                           # comma separated
comb c -k 2 -d '\n' a b c | xargs -n2 echo       # one element per line
```

With `--json`, each line is a JSON array of strings
([JSON Lines](https://jsonlines.org/)). That handles any element, including
ones that contain tabs or newlines, and works with `jq`:

```console
$ comb p -k 2 --json x y z
["x","y"]
["x","z"]
["y","x"]
["y","z"]
["z","x"]
["z","y"]

$ comb c -k 2 --json a b c | jq -r 'join("+")'
a+b
a+c
b+c
```

### Repeated elements

Repeat an element to let it appear more than once in a result. The input is
treated as a multiset, so no result is printed twice:

```console
$ comb c -k 2 a a b
a	a
a	b

$ comb p a a b
a	a	b
a	b	a
b	a	a
```

Results are in lexicographic order of the elements as they were given, not
sorted by value.

`--repeat` lets every element appear any number of times, up to the result
size, and `--max-repeat N` lets every element appear up to N times, however
often it was given:

```console
$ comb c -k 3 --repeat a b
a	a	a
a	a	b
a	b	b
b	b	b

$ comb p -k 3 --max-repeat 2 --count a b c
24
```

### Orders

Results come in lexicographic order unless `--order` names another. The
combination orders are `lexicographic`, `colexicographic`, `revolving_door`,
`cool_lex`, `chase` and `eades_mckay`. The permutation orders are
`lexicographic`, `reflected`, `myrvold_ruskey`, `multiset_swap`,
`steinhaus_johnson_trotter`, `heap`, `cool_lex` and `two_change`. Names ignore
case, and a hyphen may stand for an underscore:

```console
$ comb p --order heap a b c
a	b	c
b	a	c
c	a	b
a	c	b
b	c	a
c	b	a
```

Not every order fits every input. When one does not, `comb` says why and which
orders do, and exits with code 2:

```console
$ comb p --order heap a a b
comb: heap needs values that do not repeat, but 'a' appears 2 times. These orders support this setup: lexicographic, multiset_swap, cool_lex, two_change.
Try 'comb --help' for more information.
```

### Reading elements from standard input

```sh
ls *.csv | comb c -k 2         # every pair of CSV files
comb c -k 3 < names.txt
```

Empty lines are skipped, and Windows line endings are accepted.

### Counting

`--count` prints how many results there are without generating them. Counts
are exact, even past the range of a 64-bit integer:

```console
$ comb p --count $(seq 1 21)
51090942171709440000
```

Sets larger than that are still generated in order, so you can take the first
few with `head`:

```console
$ comb p $(seq 1 21) | head -2
1	2	3	4	5	6	7	8	9	10	11	12	13	14	15	16	17	18	19	20	21
1	2	3	4	5	6	7	8	9	10	11	12	13	14	15	16	17	18	19	21	20
```

### Exit codes

| Code | Meaning                            |
|------|------------------------------------|
| 0    | Success.                           |
| 1    | An error while generating results. |
| 2    | Invalid arguments.                 |

`comb` stops quietly with code 0 when the reader of its output goes away, as
in `comb p a b c d | head -3`.

## Getting the executable

The [CLI native executables](../.github/workflows/cli-native.yml) workflow
builds `comb` for Linux (x86_64), macOS on Intel (x86_64) and macOS on Apple
silicon (arm64) whenever the CLI changes and for release tags. Download the
`comb-<platform>` artifact from a successful run, then:

```sh
unzip comb-<platform>.zip            # GitHub wraps each artifact in a zip
tar -xzf comb-<platform>.tar.gz
./comb --version
```

The macOS executables are not signed. If macOS blocks one that was downloaded
with a browser, clear its quarantine flag:

```sh
xattr -d com.apple.quarantine comb
```

## Building from source

Run these from the root of the repository. The CLI builds against the library
module in the same build.

```sh
mvn install                                   # library and CLI, with tests
java -jar combinatorics-cli/target/comb.jar p a b c
```

To build the native executable, use a
[GraalVM](https://www.graalvm.org/downloads/) for JDK 25 as `JAVA_HOME`:

```sh
mvn -Pnative -pl combinatorics-cli -am package
combinatorics-cli/target/comb p a b c
```

Native image builds for the platform it runs on and can't cross-compile, so
build on each operating system and CPU you need, as the workflow does.

`combinatorics-cli/smoke-test.sh` runs a built executable end to end:

```sh
combinatorics-cli/smoke-test.sh combinatorics-cli/target/comb
combinatorics-cli/smoke-test.sh java -jar combinatorics-cli/target/comb.jar
```

The CLI module is not deployed to Maven repositories.

## License

Apache License 2.0. See [LICENSE](../LICENSE).
