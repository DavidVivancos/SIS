// What does it change to be able to return? Section 7.4.
//
// The world of crossover.cpp again, with its modest judge of four trials. In
// one run whatever was accepted stays for ever. In the other, it can be undone.
#include <algorithm>
#include <cmath>

#include "shared/crossover.hpp"
#include "sis/sis.hpp"

using namespace crossover;

void experiment(bool way_back, int cycles = 6000, int trials = 4, int uses = 25) {
    sis::Rng rng(1);
    double quality = 0.10;
    int accepted = 0, harmful = 0, undone = 0, regretted = 0;
    for (int n = 0; n < cycles; n++) {
        bool good = rng.unit() < chance(quality);
        double effect = good ? GAIN : -LOSS;
        double seen = effect + NOISE / std::sqrt(trials) * rng.normal();
        if (seen <= GAIN / 2) continue;
        accepted++;                                     // the judge accepts
        harmful += !good;
        double before = quality;
        quality = std::min(quality + effect, 1.0);
        double felt = effect + NOISE / std::sqrt(uses) * rng.normal();
        if (way_back && felt < 0) {                     // the world objects
            undone++;
            regretted += good;
            quality = before;
        }
    }
    std::printf("%s quality %.2f, %d accepted, %d harmful, %d undone, %d regretted\n",
                way_back ? "with the way back:   " : "without the way back:", quality,
                accepted, harmful, undone, regretted);
}

int main() {
    experiment(false);
    experiment(true);
    sis::reason("7.4");
}
