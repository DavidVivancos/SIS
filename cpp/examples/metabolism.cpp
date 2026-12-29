// When should a loop sleep? Section 6.5.
//
// Every day the software earns in proportion to its quality. Every cycle costs.
// From time to time the world changes. Three owners run the same loop.
#include <algorithm>
#include <deque>
#include <numeric>
#include <string>

#include "sis/sis.hpp"

const double WORTH = 10;        // what perfect software earns in a day
const double COST = 6;          // what one cycle of the loop costs
const double GAIN = 0.02;       // what a real improvement adds

void experiment(const std::string& policy, int days = 4000) {
    sis::Rng world(4), luck(104);
    double quality = 0.5, balance = 0, best = quality, sum = 0;
    bool awake = policy != "never";
    int busy = 0, slept = 0;
    std::deque<int> recent;
    for (int day = 0; day < days; day++) {
        if (world.unit() < 1.0 / 500)                       // the world changes
            quality = std::max(quality - 0.15 - 0.2 * world.unit(), 0.05);
        if (policy == "always" || (policy == "metabolic" && awake)) {
            busy++;
            balance -= COST;
            bool won = luck.unit() < 0.35 * (1 - quality);
            if (won) quality = std::min(quality + GAIN * (0.5 + luck.unit()), 1.0);
            recent.push_back(won);
            if (recent.size() > 60) recent.pop_front();
        }
        if (policy == "metabolic" && awake) {
            best = std::max(best, quality);
            if (recent.size() == 60) {                      // is it still paying?
                int wins = std::accumulate(recent.begin(), recent.end(), 0);
                if (wins / 60.0 * GAIN * WORTH * 250 < COST) {
                    awake = false;
                    slept = 0;
                    best = quality;
                }
            }
        } else if (policy == "metabolic") {                 // one bell stays awake
            slept++;
            if (quality < best - 0.05 || slept > 1500) {
                awake = true;
                recent.clear();
            }
        }
        balance += WORTH * quality;
        sum += quality;
    }
    std::printf("%-10s awake %3.0f%%   mean quality %.2f   final balance %8.0f\n",
                policy.c_str(), 100.0 * busy / days, sum / days, balance);
}

int main() {
    for (const char* policy : {"never", "always", "metabolic"}) experiment(policy);
    sis::reason("6.5");
}
