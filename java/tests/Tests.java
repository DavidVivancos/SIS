package tests;

import examples.HelloLoop;
import examples.Placebo;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import sis.*;

/** Every promise of the method that a program can check. */
public class Tests {
    static final Path GOLDEN = Path.of("../golden/hello.ledger");

    static void check(boolean promise) {
        if (!promise) throw new AssertionError("a promise is broken");
    }

    /** Runs something that has to complain, and returns the complaint. */
    static String complaint(Runnable work) {
        try {
            work.run();
        } catch (RuntimeException problem) {
            return problem.getMessage();
        }
        return "";
    }

    static final Maker<Long> ONE_LESS = new Maker<>() {
        @Override
        public String suppose(Long body, String aim, Rng rng) {
            return "one less" + aim;
        }

        @Override
        public Long build(Long body, String idea) {
            return body - 1;
        }
    };

    static final Intent<Long> SMALL = new Intent<>("be small", List.of(),
            List.of(new Measure<>("size", (b, round) -> b)));

    static Loop<Long> smallLoop(Intent<Long> intent, long units, long reserve, boolean open) {
        return new Loop<>(new Judge<>(intent), new Budget(units, reserve, Long.MAX_VALUE),
                (old, now) -> open, ONE_LESS, 10L, new Ledger());
    }

    static void knownNumbers() {
        check(new Rng(0).next() == 0xE220A8397B1DCDAFL);
        check(Ledger.digest("abc").equals(
                "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad"));
        check(Text.repr(0.1).equals("0.1") && Text.repr(3).equals("3.0"));
        check(Text.repr(-1.0 / 6).equals("-0.16666666666666666") && Text.repr(0).equals("0.0"));
        check(Text.repr(1e-7).equals("1e-07") && Text.repr(1234.5e20).equals("1.2345e+23"));
        check(Text.repr(1e15).equals("1000000000000000.0") && Text.repr(-0.0).equals("-0.0"));
        check(Text.fixed(0.125, 2).equals("0.12") && Text.fixed(2.5, 0).equals("2"));
        check(Text.signed(-1e-9, 6).equals("-0.000000") && Text.signed(7, 1).equals("+7.0"));
        check(Text.powers(99.6).equals("+1.0e+02") && Text.powers(-5e-7).equals("-5.0e-07"));
        check(Text.powers(0).equals("+0.0e+00") && Text.powers(0.012345).equals("+1.2e-02"));
    }

    /** The 800 attempts of the book, byte by byte as the Python version wrote them. */
    static void theGoldenLifeRepeatsItself() throws IOException {
        Path folder = Files.createTempDirectory("sis-golden-life");
        HelloLoop.run(folder, 300);
        HelloLoop.run(folder, 500);                         // stopped and continued
        check(Files.mismatch(folder.resolve("ledger"), GOLDEN) == -1);
        Files.writeString(folder.resolve("body"), "hello, wokld");
        check(complaint(() -> {
            try {
                HelloLoop.run(folder, 1);
            } catch (IOException problem) {
                throw new RuntimeException("a problem with the files");
            }
        }).equals("this is not the body that the ledger knows"));
        for (String file : List.of("body", "ledger", "")) Files.delete(folder.resolve(file));
    }

    static void oneAlteredByteBreaksTheChain() {
        var ledger = new Ledger(GOLDEN);
        String line = ledger.lines.get(99);
        ledger.lines.set(99, line.replace("\t-\t", "\t+\t"));
        check(complaint(ledger::verify).equals("ledger broken at entry 99"));
        ledger.lines.set(99, line);
        ledger.verify();
        ledger.lines.set(0, "no tabs at all");
        check(complaint(ledger::verify).equals("ledger broken at entry 0"));
    }

    static void reasonsCannotBreakTheFormat() {
        var ledger = new Ledger();
        ledger.remember('-', "a", "b", 0, 1, "tab\there\nand  there ");
        check(ledger.entry(0).why().equals("tab here and there"));
    }

    static void aSoundJudgeNeverGoesDownWhateverTheMaker() {
        var judge = new Judge<>(new Intent<Double>("be small", List.of(),
                List.of(new Measure<>("size", (b, round) -> b))));
        for (int seed = 0; seed < 20; seed++) {
            var rng = new Rng(seed);
            double best = 100;
            for (int i = 0; i < 300; i++) {
                double child = best + 10 * rng.normal();
                boolean accepted = judge.challenge(child, best).accepted();
                check(accepted == child < best);
                if (accepted) best = child;
            }
        }
    }

    static void nothingThatEntersIsBeyondRecall() {
        var loop = smallLoop(SMALL, 7, 3, true);
        check(loop.run() == 8);
        check(loop.budget.units == 3);                      // the reserve is intact
        check(loop.back("the world complained") && loop.body == 9);
        check(loop.back("and complained again") && loop.body == 10);
        check(!loop.back("born this way"));
        var marks = new StringBuilder();
        for (var e : loop.ledger.entries()) marks.append(e.mark());
        check(marks.toString().equals("=++<<"));
        check(loop.ledger.tried(Ledger.name(9L), Ledger.name(8L)));
        loop.ledger.verify();
    }

    static void aKeepDoesNotMoveWithTheParents() {
        var rule = Invariant.<Double>keep("size", b -> b, 100.0, 0.01);
        double size = 100;
        while (rule.holds().test(size + 1)) size++;
        check(size == 101 && rule.name().equals("keep size"));
    }

    static void whateverLeavesTheBoundaryIsNeverJudged() {
        var intent = new Intent<Long>("x", List.of(new Invariant<>("never asked", b -> {
            throw new AssertionError("the judge was asked");
        })), List.of());
        var loop = smallLoop(intent, 5, 0, false);
        check(loop.run() == 10 && loop.ledger.lines.size() == 6);
        check(loop.ledger.entry(5).mark() == '!');
    }

    static void theLoopCanLookBeforeItProposes() {
        var loop = smallLoop(SMALL, 2, 0, true);
        loop.sense = body -> "it weighs " + body;
        loop.diagnose = (facts, ledger, rng) -> ": " + facts + ", too much";
        loop.run();
        check(loop.ledger.entry(1).why().equals("one less: it weighs 10, too much"));
    }

    static void thePlacebo() {
        check(Placebo.experiment(1, 0).accepted() == 481);
        check(Placebo.experiment(30, 3).accepted() < 5);
    }

    static void aMakerFromOutside() {
        for (String reply : List.of(
                "{\"child\": \"hqjx m\\u0077vkp f\", \"why\": \"an h\", \"cost\": 5}",
                "hello", "[1, 2]", "{\"cost\": 1e999}", "{\"child\"", "", "{\"child\": [1]}",
                "{\"child\": \"too short\"}",
                "{\"child\": \"zqjx mwvkp f\", \"cost\": -1000000}")) {
            var loop = hire(List.of("echo", reply), 10);
            boolean good = reply.contains("5");
            check(loop.body.equals(good ? "hqjx mwvkp f" : HelloLoop.SEED));
            check(loop.budget.spent == (good ? 8 : reply.contains("child\": \"too") ? 2 : 4));
        }
        check(hire(List.of("no-such-program"), 10).body.equals(HelloLoop.SEED));
        check(hire(List.of("sleep", "9"), 1).body.equals(HelloLoop.SEED));
        check(Json.object(Json.quote("{").replace("\"{\"", "{\"a\": \"\\\\ \\\"\\n\", \"b\" : 7 }"))
                .toString().equals("{a=\\ \"\n, b=7}"));
        String strange = "tab\t, \"quotes\", \\ and \u03c3 \ud83d\udd01";
        check(Json.object("{\"a\":" + Json.quote(strange) + "}").get("a").equals(strange));
    }

    static Loop<String> hire(List<String> command, int timeout) {
        var loop = new Loop<>(new Judge<>(HelloLoop.INTENT), new Budget(100), (old, now) -> true,
                new CommandMaker(command, timeout), HelloLoop.SEED, new Ledger());
        check(loop.cycle());
        loop.ledger.verify();
        return loop;
    }

    static void theNumbersOfTheBook() {
        for (int level = 0; level < 6; level++)
            check(Theory.depth(4096 * Math.pow(64, level)) == level);
        check(Theory.testsNeeded(10, 10, 0.05, 0.2) == 13);
        check(Theory.testsNeeded(10, 1, 0.05, 0.2) == 1237);
        check(Theory.testsNeeded(10, 0.1, 0.05, 0.2) == 123652);
        check(Math.abs(Theory.failureBound(1000, 0.95) - 0.003) < 1e-5);
        check(Math.abs(Theory.bestStep(0.05) - 19.5) < 0.05);
        double p = Theory.crossover(0.067, 0.309, 1, 1);
        check(Math.abs(p - 0.088) < 1e-3);
        check(Math.abs(Theory.viability(p, 0.067, 0.309, 1, 1) - 1) < 1e-12);
    }

    /** Where a device can be: the stub, which slots are sound, the slot that runs. */
    record State(int good, int tries, int sound, int running) {
        Stub stub() {
            var stub = new Stub();
            stub.good = (byte) good;
            stub.tries = (byte) tries;
            return stub;
        }

        static State of(Stub stub, int sound, int running) {
            return new State(stub.good, stub.tries, sound, running);
        }
    }

    /**
     * The stub is so small that we do not test it: we try everything. Follow
     * every possible history of a device whose newcomers may be sound or broken,
     * with the power failing at any moment, and check two promises.
     */
    static int everyHistoryOfTheStubIsSafe() {
        var seen = new HashSet<State>();
        var todo = new ArrayDeque<>(List.of(new State(0, 0, 0b01, 0)));
        while (!todo.isEmpty()) {
            State here = todo.pop();
            if (!seen.add(here)) continue;
            // promise 1: the slot marked good always holds a sound body
            check((here.sound >> here.good & 1) == 1);
            // promise 2: if nobody says that all is well, the fourth start at the
            // latest runs a sound body again
            Stub later = here.stub();
            int slot = 0;
            for (int i = 0; i < 4; i++) slot = later.start();
            check((here.sound >> slot & 1) == 1);

            Stub next = here.stub();                    // the power fails, or it restarts
            slot = next.start();
            todo.add(State.of(next, here.sound, slot));
            if ((here.sound >> here.running & 1) == 1) {
                next = here.stub();                     // a sound body says that all is well
                next.keep(here.running);
                todo.add(State.of(next, here.sound, here.running));
            }
            if (here.running == here.good && here.tries == 0) {
                next = here.stub();                     // a newcomer, sound or broken
                next.offer(3);
                int idle = 2 >> here.good;
                todo.add(State.of(next, here.sound | idle, here.running));
                todo.add(State.of(next, here.sound & ~idle, here.running));
            }
        }
        return seen.size();
    }

    public static void main(String[] args) throws IOException {
        knownNumbers();
        theGoldenLifeRepeatsItself();
        oneAlteredByteBreaksTheChain();
        reasonsCannotBreakTheFormat();
        aSoundJudgeNeverGoesDownWhateverTheMaker();
        nothingThatEntersIsBeyondRecall();
        aKeepDoesNotMoveWithTheParents();
        whateverLeavesTheBoundaryIsNeverJudged();
        theLoopCanLookBeforeItProposes();
        thePlacebo();
        theNumbersOfTheBook();
        aMakerFromOutside();
        Text.print("%d states of the stub visited, all safe", everyHistoryOfTheStubIsSafe());
        Text.print("all the promises are kept");
    }
}
