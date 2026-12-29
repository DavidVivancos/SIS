// A sine for a machine that has none: three coefficients, four multiplications.
#pragma once
#include <algorithm>
#include <array>
#include <cmath>
#include <numbers>
#include <string>
#include <vector>

#include "sis/sis.hpp"

namespace sine {

using Body = std::array<double, 3>;
const Body TAYLOR = {1.0, -1.0 / 6, 1.0 / 120};         // what the textbook says

struct Point { double x, x2, y; };

inline const std::vector<Point> TRUTH = [] {            // 0 to 90 degrees
    std::vector<Point> points;
    for (int i = 0; i < 257; i++) {
        double x = i * std::numbers::pi / 512;
        points.push_back({x, x * x, std::sin(x)});
    }
    return points;
}();

inline double worst_error(const Body& c) {
    double worst = 0;
    for (auto [x, x2, y] : TRUTH)
        worst = std::max(worst, std::abs(x * (c[0] + x2 * (c[1] + x2 * c[2])) - y));
    return worst;
}

inline sis::Intent<Body> intent() {
    return {"sine from 0 to 90 degrees in four multiplications",
            {{"three coefficients", [](const Body& c) { return c.size() == 3; }},
             {"no wild numbers",
              [](const Body& c) {
                  return std::max({std::abs(c[0]), std::abs(c[1]), std::abs(c[2])}) < 2;
              }}},
            {{"worst error", [](const Body& c, int) { return worst_error(c); }}}};
}

// Moves one coefficient, or all of them together, by a blind amount.
class Nudge : public sis::Maker<Body> {
public:
    explicit Nudge(double low = -6, double high = -1, double together = 0.5)
        : low(low), high(high), together(together) {}

    std::string suppose(const Body&, const std::string&, sis::Rng& rng) override {
        double size = std::pow(10, low + (high - low) * rng.unit());
        std::size_t one = rng.below(3);
        bool all = rng.unit() < together;
        for (std::size_t i = 0; i < 3; i++)
            move[i] = all || i == one ? size * rng.normal() : 0;
        return sis::format("nudge %+.1e %+.1e %+.1e", move[0], move[1], move[2]);
    }

    Body build(const Body& body, const std::string&) override {
        return {body[0] + move[0], body[1] + move[1], body[2] + move[2]};
    }

private:
    double low, high, together;
    Body move{};
};

// Twenty thousand attempts. It counts the improvements too.
inline sis::Loop<Body> run(int& improvements, int cycles = 20000) {
    static Nudge maker;
    sis::Loop<Body> loop({intent()}, {cycles * 4}, sis::anywhere, maker, TAYLOR);
    improvements = 0;
    while (loop.cycle())
        improvements += loop.ledger.entry(loop.ledger.lines.size() - 1).mark == '+';
    return loop;
}

}  // namespace sine
