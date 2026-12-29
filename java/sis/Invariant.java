package sis;

import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;

/** Something that must hold in every body that ever runs. */
public record Invariant<B>(String name, Predicate<B> holds) {

    /**
     * An invariant taken from the present: no worse than today. The limit is
     * fixed once, from the body of today.
     */
    public static <B> Invariant<B> keep(String name, ToDoubleFunction<B> of, B today,
                                        double slack) {
        double limit = of.applyAsDouble(today) * (1 + slack);
        return new Invariant<>("keep " + name, body -> of.applyAsDouble(body) <= limit);
    }
}
