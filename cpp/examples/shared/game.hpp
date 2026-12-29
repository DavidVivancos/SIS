// A game that adapts to the player. The body is a rule with three numbers:
// where the difficulty starts, how much it rises after a win and how much it
// falls after a defeat.
#pragma once
#include <algorithm>
#include <array>
#include <cmath>
#include <string>
#include <vector>

#include "sis/sis.hpp"

namespace game {

using Body = std::array<double, 3>;
const Body SEED = {0.5, 0, 0};                          // one difficulty for all

// From clumsy to brilliant.
inline double skill(int player) { return (player + 1) / 10.0; }
inline constexpr int PLAYERS = 9;

// One evening of rounds. `after(won)` hears how each one ends.
template <class Listener>
void play(const Body& body, double skill, std::uint64_t seed, Listener after) {
    auto [level, up, down] = body;
    sis::Rng rng(seed);
    for (int round = 0; round < 60; round++) {
        bool won = rng.unit() < 1 / (1 + std::exp(12 * (level - skill)));
        level = std::clamp(won ? level + up : level - down, 0.0, 1.0);
        after(won);
    }
}

// Win share for every kind of player.
inline std::array<double, PLAYERS> table(const Body& body, int evenings, int base) {
    std::array<double, PLAYERS> shares{};
    for (int i = 0; i < PLAYERS; i++) {
        for (int e = 0; e < evenings; e++) {
            int wins = 0;
            play(body, skill(i), std::uint64_t(base + 100 * i + e),
                 [&](bool won) { wins += won; });
            shares[i] += wins / 60.0;
        }
        shares[i] /= evenings;
    }
    return shares;
}

// How far the players are from six wins in ten, on average.
inline double distance(const Body& body, int round) {
    double sum = 0;
    for (double w : table(body, 6, 7000 * (round + 1))) sum += std::abs(w - 0.6);
    return sum / PLAYERS;
}

inline sis::Intent<Body> intent() {
    return {"every player wins about six times in ten",
            {{"steps are small and forward",
              [](const Body& b) {
                  return 0 <= b[1] && b[1] <= 0.2 && 0 <= b[2] && b[2] <= 0.2
                         && 0 <= b[0] && b[0] <= 1;
              }}},
            {{"distance", distance}}};
}

class Turn : public sis::Maker<Body> {
public:
    std::string suppose(const Body&, const std::string&, sis::Rng& rng) override {
        at = rng.below(3);
        by = 0.05 * rng.normal();
        return sis::format("number %zu by %+.3f", at + 1, by);
    }

    Body build(const Body& body, const std::string&) override {
        Body child = body;
        child[at] += by;
        return child;
    }

private:
    std::size_t at = 0;
    double by = 0;
};

}  // namespace game
