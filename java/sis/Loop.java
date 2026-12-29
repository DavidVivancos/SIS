package sis;

import java.util.HashMap;
import java.util.Map;
import java.util.function.BiPredicate;
import java.util.function.Function;

/**
 * The loop: seven movements, always in this order. Intent, judge, budget and
 * boundary are given; the maker is hired; the body and the ledger are grown.
 */
public final class Loop<B> {
    public final Judge<B> judge;                            // given, with the intent inside
    public final Budget budget;                             // given
    public final BiPredicate<B, B> boundary;                // given: may old become new?
    public final Maker<B> maker;                            // hired
    public B body;                                          // grown
    public final Ledger ledger;                             // grown
    public final Map<String, B> shelf = new HashMap<>();    // every body that entered, by name

    /** Where to look, and what to look for. Without them, there is one place. */
    public Function<B, String> sense = body -> "";
    public Diagnosis diagnose = (facts, ledger, rng) -> "";

    @FunctionalInterface
    public interface Diagnosis {
        String aim(String facts, Ledger ledger, Rng rng);
    }

    public Loop(Judge<B> judge, Budget budget, BiPredicate<B, B> boundary, Maker<B> maker,
                B body, Ledger ledger) {
        this.judge = judge;
        this.budget = budget;
        this.boundary = boundary;
        this.maker = maker;
        this.body = body;
        this.ledger = ledger;
        String name = Ledger.name(body);
        shelf.put(name, body);
        if (ledger.lines.isEmpty())
            ledger.remember('=', "-".repeat(12), name, 0, 0, judge.intent().purpose());
        else if (!name.equals(ledger.current()))            // somebody touched it
            throw new IllegalStateException("this is not the body that the ledger knows");
    }

    /** One turn. Returns false when it is time to rest. */
    public boolean cycle() {
        if (!budget.allows(1)) return false;                // stasis
        var rng = new Rng(ledger.seed());
        String facts = sense.apply(body);                   // 1 sense
        String aim = diagnose.aim(facts, ledger, rng);      // 2 diagnose
        String idea = maker.suppose(body, aim, rng);        // 3 suppose
        B child = maker.build(body, idea);                  // 4 build
        Proof proof = boundary.test(body, child)
                ? judge.challenge(child, body)              // 5 challenge
                : new Proof('!', 0, 0, "left the boundary");
        String parent = Ledger.name(body), name = Ledger.name(child);
        if (proof.accepted()) {                             // 6 decide
            shelf.put(name, child);
            body = child;
        }
        long cost = maker.cost() + proof.cost();
        budget.spend(cost);
        ledger.remember(proof.mark(), parent, name, proof.gain(), cost,
                idea + " " + proof.why());                  // 7 remember
        return true;
    }

    public B run() {
        while (cycle()) {}
        return body;
    }

    /** The way back: return to the parent of the current body. */
    public boolean back(String why) {
        String here = Ledger.name(body);
        for (int n = ledger.lines.size() - 1; n >= 0; n--) {
            var e = ledger.entry(n);
            if (e.mark() != '+' || !e.child().equals(here)) continue;
            B parent = shelf.get(e.parent());
            if (parent == null) return false;               // it was not kept
            budget.spend(1);                                // from the reserve
            ledger.remember('<', here, e.parent(), -e.gain(), 1, why);
            body = parent;
            return true;
        }
        return false;                                       // born this way
    }
}
