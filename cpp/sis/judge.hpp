// The judge: the only part of the loop that has to be trusted.
#pragma once
#include <cmath>
#include <cstdint>
#include <string>
#include <vector>

#include "intent.hpp"

namespace sis {

struct Proof {
    char mark;              // '+' accept, '-' reject, '!' an invariant broke
    double gain = 0;
    std::int64_t cost = 0;
    std::string why = "";

    bool accepted() const { return mark == '+'; }
};

template <class Body> struct Judge {
    Intent<Body> intent;
    int trials = 1;         // paired observations of each measure
    double doubt = 0;       // standard errors that the gain must clear
    double least = 0;       // the smallest gain worth having

    // Compares a child with its parent, never with a wish.
    Proof challenge(const Body& child, const Body& parent) const {
        std::int64_t cost = 0;
        for (const auto& rule : intent.invariants) {    // what may never break
            cost++;
            if (!rule.holds(child)) return {'!', 0, cost, "broke: " + rule.name};
        }
        std::vector<double> gains;
        for (int round = 0; round < trials; round++) {  // what may get better
            cost++;
            double sum = 0;
            for (const auto& m : intent.measures) {
                double old = m.of(parent, round);
                double now = m.of(child, round);
                sum += m.weight * m.gain(old, now);
            }
            gains.push_back(sum);
        }
        double n = trials, mean = 0, spread = 0, error = 0;
        for (double g : gains) mean += g;
        mean /= n;
        for (double g : gains) spread += (g - mean) * (g - mean);
        if (trials > 1) error = std::sqrt(spread / (n - 1) / n);
        bool sure = mean - doubt * error > least;       // when in doubt, keep
        return {sure ? '+' : '-', mean, cost};
    }
};

}  // namespace sis
