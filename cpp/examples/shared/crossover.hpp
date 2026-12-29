// A world where every change helps or harms by the same amount, and where
// good ideas become rare as the quality rises.
#pragma once

namespace crossover {

const double GAIN = 0.010, LOSS = 0.010, NOISE = 0.020;     // how badly we see

// How often a proposal is a real improvement, at this quality.
inline double chance(double quality) { return 0.5 * (1 - quality); }

}  // namespace crossover
