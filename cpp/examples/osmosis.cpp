// What should I do with my neighbor's discovery? Section 7.7.
//
// Twenty copies of the same software live in twenty similar worlds. When one
// of them finds an improvement it pins the news on a board. The others can
// ignore it, copy it, or judge it at home.
#include <cmath>
#include <optional>
#include <set>
#include <string>
#include <vector>

#include "sis/sis.hpp"

const int SIZE = 12, HOMES = 20;

using Point = std::vector<double>;

double error(const Point& body, const Point& world) {
    double sum = 0;
    for (int i = 0; i < SIZE; i++) sum += std::abs(body[i] - world[i]);
    return sum / SIZE;
}

// Each home may judge one idea per turn. Mean error after every turn.
std::vector<double> experiment(const std::string& policy, int seed = 1, int turns = 400) {
    sis::Rng rng{std::uint64_t(seed)};
    Point common(SIZE);                                     // what they share
    for (double& c : common) c = rng.normal();
    std::vector<Point> worlds(HOMES, common);               // and what they do not
    for (auto& world : worlds)
        for (double& w : world) w += 0.3 * rng.normal();
    std::vector<Point> bodies(HOMES, Point(SIZE));
    std::vector<std::optional<double>> board(SIZE);         // the latest news
    std::vector<std::set<double>> heard(HOMES);             // nothing is tried twice
    std::vector<double> trail;
    for (int turn = 0; turn < turns; turn++) {
        double sum = 0;
        for (int home = 0; home < HOMES; home++) {
            std::size_t at = rng.below(SIZE);
            double value = bodies[home][at] + 0.3 * rng.normal();       // my own idea
            if (policy == "osmosis" && rng.unit() < 0.5 && board[at]
                && !heard[home].count(*board[at])) {
                value = *board[at];                                     // a neighbor's
                heard[home].insert(value);
            }
            Point child = bodies[home];
            child[at] = value;
            if (error(child, worlds[home]) < error(bodies[home], worlds[home])) {
                bodies[home] = child;
                board[at] = value;
                if (policy == "copy")                       // it worked there!
                    for (auto& body : bodies) body[at] = value;
            }
        }
        for (int home = 0; home < HOMES; home++) sum += error(bodies[home], worlds[home]);
        trail.push_back(sum / HOMES);
    }
    return trail;
}

int turns_until(const std::vector<double>& trail, double goal) {
    for (std::size_t i = 0; i < trail.size(); i++)
        if (trail[i] <= goal) return int(i) + 1;
    return 0;
}

int main() {
    std::puts("error after judging       25      100      400 ideas   ideas until 0.05");
    for (const char* policy : {"alone", "copy", "osmosis"}) {
        auto trail = experiment(policy);
        int turns = turns_until(trail, 0.05);
        std::printf("%-20s  %.4f  %.4f  %.4f          %s\n", policy, trail[24], trail[99],
                    trail[399], turns ? std::to_string(turns).c_str() : "never");
    }
    double alone = 0, osmosis = 0;
    for (int seed = 1; seed <= 20; seed++) {
        alone += turns_until(experiment("alone", seed), 0.05);
        osmosis += turns_until(experiment("osmosis", seed), 0.05);
    }
    std::printf("twenty other histories: alone %.0f ideas, osmosis %.0f\n", alone / 20,
                osmosis / 20);
    sis::reason("7.7");
}
