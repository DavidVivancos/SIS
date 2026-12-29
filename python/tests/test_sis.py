"""Every promise of the method that a program can check.

    python -m unittest"""
import pathlib
import shutil
import sys
import tempfile
import unittest

HERE = pathlib.Path(__file__).resolve().parent
sys.path[:0] = [str(HERE.parent), str(HERE.parent / "examples")]

import hello_loop
from sis import (Budget, CommandMaker, Intent, Invariant, Judge, Ledger, Loop,
                 Maker, Measure, Rng, Shelf, keep, name, theory)

GOLDEN = HERE.parent.parent / "golden" / "hello.ledger"
METHOD = HERE.parent.parent / "method"
ANYWHERE = lambda old, new: True


class OneLess(Maker):
    def suppose(self, body, aim, rng):
        return "one less"

    def build(self, body, idea):
        return body - 1


SMALL = Intent("be small", (), (Measure("size", lambda b, case: float(b)),))


def small_loop(units=7, reserve=3, body=10, **more):
    return Loop(Judge(SMALL), Budget(units, reserve=reserve), ANYWHERE,
                OneLess(), body, Ledger(), **more)


class TheLedger(unittest.TestCase):
    def test_the_golden_life_repeats_itself(self):
        with tempfile.TemporaryDirectory() as folder:
            hello_loop.run(folder, 300)
            hello_loop.run(folder, 500)             # stopped and continued
            mine = (pathlib.Path(folder) / "ledger").read_bytes()
        self.assertEqual(mine, GOLDEN.read_bytes())

    def test_one_altered_byte_breaks_the_chain(self):
        lines = GOLDEN.read_text("utf-8").splitlines()
        ledger = Ledger(GOLDEN)
        ledger.lines = list(lines)
        ledger.lines[99] = lines[99].replace("\t-\t", "\t+\t")
        with self.assertRaisesRegex(ValueError, "entry 99"):
            ledger.verify()

    def test_a_body_that_somebody_touched_is_refused(self):
        with tempfile.TemporaryDirectory() as folder:
            hello_loop.run(folder, 100)
            (pathlib.Path(folder) / "body").write_text("hello, world")
            with self.assertRaisesRegex(ValueError, "not the body"):
                hello_loop.run(folder, 1)

    def test_reasons_cannot_break_the_format(self):
        ledger = Ledger()
        ledger.remember("-", "a", "b", 0, 1, "tab\there\nand  there")
        self.assertEqual(next(ledger.entries())["why"], "tab here and there")


class TheRatchet(unittest.TestCase):
    def test_a_sound_judge_never_goes_down_whatever_the_maker(self):
        for seed in range(20):
            rng, best = Rng(seed), 100.0
            judge = Judge(SMALL)
            for _ in range(300):
                child = best + 10 * rng.normal()
                accepted = judge.challenge(child, best).accepted
                self.assertEqual(accepted, child < best)
                best = child if accepted else best

    def test_nothing_that_enters_is_beyond_recall(self):
        loop = small_loop()
        self.assertEqual(loop.run(), 8)
        self.assertEqual(loop.budget.units, 3)      # the reserve is intact
        self.assertTrue(loop.back("the world complained"))
        self.assertEqual(loop.body, 9)
        self.assertTrue(loop.back("and complained again"))
        self.assertEqual(loop.body, 10)
        self.assertFalse(loop.back("born this way"))
        marks = "".join(e["mark"] for e in loop.ledger.entries())
        self.assertEqual(marks, "=++<<")
        self.assertTrue(loop.ledger.tried(name(9), name(8)))
        self.assertTrue(loop.ledger.verify())

    def test_the_shelf_does_not_trust_labels(self):
        with tempfile.TemporaryDirectory() as folder:
            Shelf(folder).keep("good")
            place = pathlib.Path(folder) / name("good")
            self.assertEqual(Shelf(folder).fetch(name("good")), "good")
            place.rename(place.with_name(name("evil")))
            self.assertIsNone(Shelf(folder).fetch(name("evil")))

    def test_the_shelf_never_runs_what_it_opens(self):
        with tempfile.TemporaryDirectory() as folder:
            trap = pathlib.Path(folder) / "trap"
            (pathlib.Path(folder) / name("evil")).write_text(
                f"open({str(trap)!r}, 'w').close()", "utf-8")
            self.assertIsNone(Shelf(folder).fetch(name("evil")))
            self.assertFalse(trap.exists())
            for body in ("two\nlines, and a \u03c3", 0.1, (1, 2.5, "x"), [3]):
                Shelf(folder).keep(body)
                self.assertEqual(Shelf(folder).fetch(name(body)), body)


class TheIntent(unittest.TestCase):
    def test_a_keep_does_not_move_with_the_parents(self):
        rule, size = keep("size", len, "x" * 100, slack=0.01), 100
        while rule.holds("x" * (size + 1)):
            size += 1
        self.assertEqual(size, 101)

    def test_whatever_leaves_the_boundary_is_never_judged(self):
        asked = []
        intent = Intent("x", (Invariant("asked", asked.append),), ())
        loop = Loop(Judge(intent), Budget(5), lambda old, new: False,
                    OneLess(), 10, Ledger())
        loop.run()
        self.assertEqual((asked, loop.body), ([], 10))
        self.assertTrue(all(e["mark"] == "!"
                            for e in list(loop.ledger.entries())[1:]))


class TheJudge(unittest.TestCase):
    def test_the_placebo(self):
        from placebo import experiment
        self.assertGreater(experiment(1, 0)[0], 400)
        self.assertLess(experiment(30, 3)[0], 5)


class TheMaker(unittest.TestCase):
    def hire(self, code, timeout=20):
        maker = CommandMaker([sys.executable, "-c", code], timeout)
        loop = Loop(Judge(SMALL), Budget(100), ANYWHERE, maker, 10, Ledger())
        self.assertTrue(loop.cycle())
        return loop

    def test_a_good_one(self):
        loop = self.hire("import json,sys; q=json.load(sys.stdin); json.dump("
                         "dict(child=q['body']-1, why='less', cost=5),"
                         "sys.stdout)")
        self.assertEqual((loop.body, loop.budget.spent), (9, 6))

    def test_bad_ones_cannot_hurt(self):
        for code in ("raise SystemExit(1)", "print('hello')", "print('[1, 2]')",
                     "print('{\"cost\": 1e999}')", "import time; time.sleep(9)",
                     "print('{\"child\": 10, \"cost\": -1000000}')"):
            loop = self.hire(code, timeout=1)
            self.assertEqual(loop.body, 10)
            self.assertGreater(loop.budget.spent, 0)
            self.assertTrue(loop.ledger.verify())


class TheMethod(unittest.TestCase):
    """Its text is a body: it cannot change without a line in its ledger."""

    def test_its_ledger_begins_as_the_book_says(self):
        first = next(Ledger(METHOD / "ledger").entries())
        self.assertEqual((first["child"], first["link"]),
                         ("f51fe67affaa", "a4eb9f4ba13dd136"))

    def test_its_own_loop(self):
        from method import Method
        laws = "I II III IV V VI VII VIII IX X".split()
        with tempfile.TemporaryDirectory() as folder:
            copy = pathlib.Path(folder)
            (copy / "method").mkdir()
            shutil.copy(METHOD / "intent.txt", copy / "method")
            (copy / "SPEC.md").write_text("word " * 900 + "\n" + "".join(
                f"{n}. **A law.** It says something.\n" for n in laws), "utf-8")
            method = Method(copy)
            start, lines = method.text(), len(method.ledger)
            for text, yes, mark in (
                    (start + "word " * 999, True, "!"),         # too long
                    (start.replace("X. **", "Y. **"), True, "!"),
                    (start + "no evidence\n", False, "-"),
                    (start + "evidence\n", True, "+")):
                method.spec.write_text(text, "utf-8")
                self.assertFalse(method.check())
                method.decide(yes, 0, "why")
                self.assertTrue(method.check())
                self.assertEqual(method.text() == text, mark == "+")
                self.assertEqual(method.ledger.lines[-1].split("\t")[1], mark)
            self.assertEqual(len(Method(copy).ledger), lines + 4)


class TheArithmetic(unittest.TestCase):
    def test_the_numbers_of_the_book(self):
        ladder = [2 ** 12, 2 ** 18, 2 ** 24, 2 ** 30, 2 ** 36, 2 ** 42]
        self.assertEqual([theory.depth(s) for s in ladder], [0, 1, 2, 3, 4, 5])
        needed = [theory.tests_needed(10, g, 0.05, 0.2) for g in (10, 1, 0.1)]
        self.assertEqual(needed, [13, 1237, 123652])
        self.assertAlmostEqual(theory.failure_bound(1000), 0.003, 5)
        self.assertAlmostEqual(theory.best_step(0.05), 19.5, 1)
        p = theory.crossover(0.067, 0.309, 1, 1)
        self.assertAlmostEqual(p, 0.088, 3)
        self.assertAlmostEqual(theory.viability(p, 0.067, 0.309, 1, 1), 1.0)

    def test_the_dice_are_the_same_everywhere(self):
        self.assertEqual(Rng(0).next(), 0xE220A8397B1DCDAF)


if __name__ == "__main__":
    unittest.main()
