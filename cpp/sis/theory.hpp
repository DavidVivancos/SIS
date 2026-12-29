// The formulas of the book. What every letter means, where they come from and
// what to do with the answer is in the section that each one names.
#pragma once
#include <cmath>
#include <cstdint>

namespace sis::theory {

// The share of a bell curve that lies below x.
inline double below(double x) { return 0.5 * (1 + std::erf(x / std::sqrt(2.0))); }

// The x that has this share of a bell curve below it.
inline double place(double share) {
    double low = -40, high = 40;
    for (int i = 0; i < 200; i++) {
        double middle = (low + high) / 2;
        (below(middle) < share ? low : high) = middle;
    }
    return high;
}

// V. Section 4.6.
inline double viability(double p, double a, double b, double g, double l) {
    return p * (1 - b) * g / ((1 - p) * a * l);
}

// p*. Section 4.6.
inline double crossover(double a, double b, double g, double l) {
    return a * l / ((1 - b) * g + a * l);
}

// R. Section 6.4.
inline double returns(double p, double a, double b, double g, double l,
                      double uses, double value, double cost) {
    return (p * (1 - b) * g - (1 - p) * a * l) * uses * value / cost;
}

// Lines to change at once. Section 5.4.
inline double best_step(double error) { return -1 / std::log(1 - error); }

// Observations of each body. Section 4.5.
inline double tests_needed(double noise, double gain, double a, double b) {
    return std::ceil(2 * std::pow((place(1 - a) + place(1 - b)) * noise / gain, 2));
}

// Uses until an improvement has paid for itself. Section 6.3.
inline double payback(double cost, double saving) { return cost / saving; }

// Levels of cells in a body of this many bytes. Section 8.2.
inline int depth(double size, double cell = 4096, double branch = 64) {
    int levels = 0;
    for (; cell < size; cell *= branch) levels++;
    return levels;
}

// What a clean record promises. Section 9.8.
inline double failure_bound(double clean, double confidence = 0.95) {
    return -std::log(1 - confidence) / clean;
}

}  // namespace sis::theory
