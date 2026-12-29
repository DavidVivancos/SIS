// A judge that compares a body with itself, on a clock that trembles.
#pragma once
#include <string>
#include <utility>

#include "sis/sis.hpp"

namespace placebo {

const double TIME = 100, WOBBLE = 10;   // milliseconds: a 10% tremor in every run

// Returns the false accepts, and the speed that the ledger claims.
inline std::pair<int, double> experiment(int trials, double doubt, int cycles = 1000) {
    sis::Rng rng(1);
    sis::Measure<std::string> clock = {
        "time", [&](const auto&, int) { return TIME + WOBBLE * rng.normal(); }};
    sis::Judge<std::string> judge = {{"the same thing, faster", {}, {clock}}, trials, doubt};
    int accepted = 0;
    double claimed = 1;
    for (int i = 0; i < cycles; i++) {
        auto proof = judge.challenge("the same body", "the same body");
        if (!proof.accepted()) continue;
        accepted++;
        claimed *= 1 / (1 - proof.gain);
    }
    return {accepted, claimed};
}

}  // namespace placebo
