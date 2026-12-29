// When does a fixed judge stop being useful? Section 4.6.
//
// One judge stays for ever as it was on the first day. The other one grows.
#include <algorithm>
#include <cmath>
#include <utility>
#include <vector>

#include "shared/crossover.hpp"
#include "sis/sis.hpp"

using namespace crossover;
using namespace sis::theory;

// False accept rate and false reject rate of a judge with this many trials.
std::pair<double, double> judge(int trials) {
    double error = NOISE / std::sqrt(trials);
    return {1 - below((GAIN / 2 + LOSS) / error), below((GAIN / 2 - GAIN) / error)};
}

struct Day { double quality, claimed; int trials; };

std::vector<Day> experiment(bool rising, int cycles = 6000) {
    sis::Rng rng(1);
    double quality = 0.10, claimed = 0.10;
    int trials = 4, accepted = 0;
    std::vector<Day> trail;
    for (int n = 1; n <= cycles; n++) {
        bool good = rng.unit() < chance(quality);
        double effect = good ? GAIN : -LOSS;
        double seen = effect + NOISE / std::sqrt(trials) * rng.normal();
        if (seen > GAIN / 2) {
            quality = std::clamp(quality + effect, 0.0, 1.0);
            claimed += seen;
            accepted++;
        }
        if (n % 200 == 0) {
            auto [a, b] = judge(trials);
            double p = (accepted / 200.0 - a) / ((1 - b) - a);  // read from the ledger
            p = std::clamp(p, 0.002, 0.98);
            while (rising && viability(p, a, b, GAIN, LOSS) < 4)
                std::tie(a, b) = judge(++trials);
            accepted = 0;
        }
        trail.push_back({quality, claimed, trials});
    }
    return trail;
}

int main() {
    auto [a, b] = judge(4);
    double p = sis::theory::crossover(a, b, GAIN, LOSS);
    std::printf("judge with 4 trials: false accepts %.1f%%, false rejects %.1f%%\n",
                100 * a, 100 * b);
    std::printf("crossover p* = %.3f, reached at quality %.2f\n\n", p, 1 - 2 * p);
    auto fixed = experiment(false), rising = experiment(true);
    std::puts("cycle    fixed judge            rising judge");
    std::puts("         real  claimed          real  claimed  trials");
    for (int n : {1, 500, 1000, 2000, 4000, 6000}) {
        const Day &f = fixed[n - 1], &r = rising[n - 1];
        std::printf("%5d    %.2f  %.2f             %.2f  %.2f     %d\n", n, f.quality,
                    f.claimed, r.quality, r.claimed, r.trials);
    }
    sis::reason("4.6");
}
