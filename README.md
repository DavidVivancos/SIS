<div align="center">

![A mechanical canary repairs its own wing](docs/sis.jpg)

# 🔁 Self Improving Software (SIS)

### The Never Ending Code

*Software that keeps improving itself, for as long as somebody needs it.<br>
These are the programs of the book by David Vivancos, in five languages.*

[📖 The book: sisloop.com][book] &nbsp;·&nbsp;
🛒 Paperback and Kindle: [English][amazon-en], [Español][amazon-es] &nbsp;·&nbsp;
[🧠 The book in PDF, at Artificiology][club]<br>
[🏛️ Encyclopedia of Lost Minds](https://lostmindsai.com) &nbsp;·&nbsp;
[✍️ Author](https://www.vivancos.com)

![Python](https://img.shields.io/badge/python-3.9+-3776AB?logo=python&logoColor=white)
![C++](https://img.shields.io/badge/C++-20-00599C?logo=cplusplus&logoColor=white)
![Java](https://img.shields.io/badge/java-17+-E76F00?logo=openjdk&logoColor=white)
![Rust](https://img.shields.io/badge/rust-2021-B7410E?logo=rust&logoColor=white)
![Assembly](https://img.shields.io/badge/assembly-x86--64-444444)
![Dependencies](https://img.shields.io/badge/dependencies-none-2E7D32)
![License](https://img.shields.io/badge/code-MIT-6C5CE7)

</div>

---

## One minute

```
git clone https://github.com/DavidVivancos/SIS
cd SIS/python
python examples/hello.py 200
```

Run the last line a few times. Then open `examples/hello.py` and look at line 4.
When you downloaded it, it said:

```python
BODY = "zqjx mwvkp f"
```

You have not touched the file. It has 29 lines, and it uses no artificial
intelligence at all.

There is nothing to install: no packages, no network, no keys, no models.

In Assembly, on x86-64 Linux, there is no source to go back to: the program is a
file of 512 bytes, and it rewrites itself.

```
cd ../asm
nasm -f bin -o hello hello.asm && chmod +x hello
./hello 200
```

---

## Twenty-four questions

Each program asks one question and gives its answer on your screen. The reason
is in the book, in the section on the right.

| `python examples/…` | The question it answers | Why? |
|---|---|:-:|
| `drift.py` | What happens to a program that nobody touches? | 1.3 |
| `hello.py 200` | How small can a self-improving program be? | 2.1 |
| `hello_loop.py state 400` | Can a life continue in another language? | 2.6 |
| `sine.py` | Can it find an answer that nobody has given it? | 2.7 |
| `cheat.py` | What does it do with what we forgot to say? | 2.8 |
| `wall.py` | What if a never is false on the first day? | 3.3 |
| `evidence.py` | How many faults get past each kind of test? | 4.2 |
| `placebo.py` | How much progress does a judge see in nothing? | 4.5 |
| `crossover.py` | When does a fixed judge stop being useful? | 4.6 |
| `outside_maker.py demo` | How do I connect a maker of my own? | 5.1 |
| `step.py` | How large should a change be? | 5.4 |
| `portfolio.py` | Whom should we hire, if we do not know? | 5.5 |
| `metabolism.py` | When should a loop sleep? | 6.5 |
| `memory.py` | How much is a failure worth? | 7.3 |
| `wayback.py` | What does it change to be able to return? | 7.4 |
| `lessons.py` | What do twenty thousand lines have to say? | 7.5 |
| `osmosis.py` | What should I do with my neighbor's discovery? | 7.7 |
| `scale.py` | What does a change cost in a very large body? | 8.3 |
| `pager.py` | Which page should leave the memory? | 9.2 |
| `blur.py` | How many multiplications does a blur need? | 9.3 |
| `game.py` | How difficult should the next round be? | 9.4 |
| `balance.py` | What does the robot learn if its exam is perfect? | 9.5 |
| `meta.py` | What does it cost to improve the improver? | 10.3 |
| `method.py` | How does this method improve itself? | 10.9 |

If you only have time for one, run `cheat.py`.

Twenty-one of them are also in `cpp/examples` and in `java/examples`, with the
same names (in Java, `HelloLoop` is `hello_loop`). Three stay in Python: the
bodies of `cheat.py` and `evidence.py` are Python programs, and `method.py` takes
care of the method itself.

---

## Five languages, one life

| | The loop | Experiments | It needs |
|---|:-:|:-:|---|
| `python/` | ✅ | 24 | Python 3.9 or later |
| `cpp/` | ✅ | 21 | a C++20 compiler and CMake |
| `java/` | ✅ | 21 | Java 17 or later |
| `rust/` | ✅ | 2 | Rust |
| `asm/` | ✅ | 3 | NASM and `ld`, on x86-64 Linux |

Each one has its own dice, judge, budget, ledger and way back, and depends on
nobody. A life that begins in one of them can go on in another:

```
python golden/relay.py
```

It gives every language that you have built a part of the same 800 attempts. The
801 lines that come out must be the ones of `golden/hello.ledger`, byte by byte.

---

## The book

The programs say what happens. The book says why, and how to do it with a
system of your own.

<p align="center">
<a href="https://www.amazon.com/dp/B0HY6P4NHG"><img src="docs/cover-en.jpg" width="230" alt="Cover of the English edition: the letters S, I and S are three machines, and below them two mechanical hands write on a paper tape"></a>
&nbsp;&nbsp;&nbsp;
<a href="https://www.amazon.es/dp/B0HY66RHSX"><img src="docs/cover-es.jpg" width="230" alt="Portada de la edición en español: las letras S, I y S son tres máquinas, y debajo dos manos mecánicas escriben en una cinta de papel"></a>
</p>

| | Here | [The book][book] | [Artificiology][club] |
|---|:-:|:-:|:-:|
| The loop, complete, in five languages | ✅ | | |
| The experiments, ready to run | ✅ | | |
| Why they come out as they do | | ✅ | ✅ |
| The ten laws | one | ✅ | ✅ |
| The two numbers that tell you if a loop is improving anything, and if it is worth its price | | ✅ | ✅ |
| Ten questions for the first day of a system of your own | | ✅ | ✅ |
| The exact reference of the method | | on paper | as a file, to give to your own AI |
| The whole book in PDF, with the other books of the author | | | ✅ |

The law that you can have for nothing is the fourth: *Trust the judge, never the
maker; and no judge stays good for ever.*

**Get the book: [in English, at Amazon.com][amazon-en] or [en español, en Amazon.es][amazon-es]** &nbsp;·&nbsp; **[Read it at Artificiology][club]**

---

## Connect a maker of your own

The makers of this repository are blind on purpose: a pair of dice and nothing
else. To hire a better one, such as a language model, write a program that reads
one JSON object and writes another:

```
reads   {"body": ..., "aim": ..., "seed": ...}
writes  {"child": ..., "why": "...", "cost": 1}
```

`outside_maker` is a complete example, in Python, C++ and Java. The maker and the
loop do not even need to speak the same language. Nothing else has to change,
because the loop never trusts the maker.

If you connect one, [show us what it did](../../issues/new/choose), with the last
lines of its ledger.

---

## Check everything

From the root of the repository:

```
cd python
python -m unittest                       # every promise that a program can check
python -m sis ../golden/hello.ledger     # read and verify a ledger

cd ../cpp
cmake -B build && cmake --build build
ctest --test-dir build
build/verify ../golden/hello.ledger

cd ../java
javac -d build sis/*.java examples/*.java tests/*.java
java -cp build tests.Tests
java -cp build examples.Verify ../golden/hello.ledger

cd ../rust
cargo test --release
cargo run --release --bin verify -- ../golden/hello.ledger

cd ../asm
make test
build/verify ../golden/hello.ledger

cd ..
python golden/relay.py                   # and now, all of them together
```

On Linux, the programs print the numbers of the book, the same ones in every
version of Python from 3.9 on, and the experiments in C++ print exactly the same
text. On another system, or in Java, the last digit of a sine or of a power can be
another one. Then a few experiments take another road, to a place as good. The
golden life uses neither, so it has to be the same everywhere.

Two programs go their own way in every language: `hello` throws real dice, and
`outside_maker` brings its own.

| Path | What it is |
|---|---|
| `python/sis/` | the library |
| `python/examples/` | the twenty-four programs |
| `cpp/sis/`, `java/sis/` | the same library in C++, only headers, and in Java |
| `cpp/examples/`, `java/examples/` | twenty-one of the programs, and `verify` |
| `rust/src/` | the same loop in Rust, and a stub for very small devices |
| `asm/`, `asm/sis/` | the same loop in Assembly, and a stub of 28 bytes |
| `golden/` | a life of 800 attempts, to compare with yours |
| `intents/` | an intent and a budget, as an example |
| `method/` | the intent and the ledger of the method itself |

To run one program:

```
build/sine                               # in cpp/ and in asm/
java -cp build examples.Sine             # in java/
java examples/Sine.java                  # in java/, from Java 22 on: no need to build
```

---

## Improve the method

The method has a loop of its own. Its memory is `method/ledger`, and for now it
has one line. The body in that line, `f51fe67affaa`, is the reference of the
book, Appendix A.

If you have read it, have found something that makes it better, and can show it,
[open an issue](../../issues/new/choose). Say which sentence you would change,
why, and what you measured. The door does not ask who you are, or even if you
are a person. Whatever the answer is, it leaves a line in the ledger.

---

## Questions

**Where is the text of the book?** On paper and on Kindle, [in English][amazon-en]
and [in Spanish][amazon-es], and in PDF for the subscribers of
[Artificiology][club]. All the links are at [sisloop.com][book]. This repository
holds the programs.

**Can I use the code in my own product?** Yes. It is under the MIT license.

**Can I use the text or the pictures?** No, only the code is open. The book, with
its text, figures, plates and covers (the ones on this page too), is
© 2026 David Vivancos, all rights reserved.

---

## Citation

```bibtex
@book{vivancos2026sis,
  title  = {Self Improving Software: The Never Ending Code},
  author = {Vivancos, David},
  year   = {2026},
  url    = {https://sisloop.com}
}
```

[book]: https://sisloop.com
[amazon-en]: https://www.amazon.com/dp/B0HY6P4NHG
[amazon-es]: https://www.amazon.es/dp/B0HY66RHSX
[club]: https://artificiology.com/?utm_source=github&utm_medium=readme&utm_campaign=sis
