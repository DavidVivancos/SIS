package sis;

import java.util.List;

/**
 * The intent: why the software exists, what may never break, and what may
 * always get better.
 */
public record Intent<B>(String purpose, List<Invariant<B>> invariants,
                        List<Measure<B>> measures) {}
