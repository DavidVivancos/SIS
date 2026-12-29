package sis;

import java.util.Arrays;
import java.util.List;

/**
 * Many makers, one budget. Each one is hired in proportion to what it has
 * earned per unit spent, and nobody is ever fired completely.
 */
public final class Portfolio<B> implements Maker<B> {
    private final List<Maker<B>> makers;
    private final double curiosity;
    private final double[] earned, spent;
    private int now = 0;

    public Portfolio(List<Maker<B>> makers) {
        this(makers, 0.1);
    }

    public Portfolio(List<Maker<B>> makers, double curiosity) {
        this.makers = makers;
        this.curiosity = curiosity;
        earned = new double[makers.size()];
        spent = new double[makers.size()];
        Arrays.fill(earned, 1);
        Arrays.fill(spent, 1);
    }

    public double[] share() {
        var worth = new double[earned.length];
        double whole = 0;
        for (int i = 0; i < worth.length; i++) whole += worth[i] = earned[i] / spent[i];
        for (int i = 0; i < worth.length; i++)
            worth[i] = curiosity / worth.length + (1 - curiosity) * worth[i] / whole;
        return worth;
    }

    @Override
    public String suppose(B body, String aim, Rng rng) {
        double ticket = rng.unit();
        double[] shares = share();
        for (now = 0; now < shares.length - 1; now++)
            if ((ticket -= shares[now]) < 0) break;
        return makers.get(now).suppose(body, aim, rng);
    }

    @Override
    public B build(B body, String idea) {
        return makers.get(now).build(body, idea);
    }

    @Override
    public long cost() {
        return makers.get(now).cost();
    }

    /** Old success fades, so a maker has to keep earning its place. */
    public void reward(double gain, double cost) {
        final double memory = 0.98;
        for (int i = 0; i < earned.length; i++) {
            earned[i] *= memory;
            spent[i] = Math.max(spent[i] * memory, 1);
        }
        earned[now] += Math.max(gain, 0);
        spent[now] += cost;
    }
}
