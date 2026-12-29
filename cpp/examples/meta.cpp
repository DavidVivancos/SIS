// What does it cost to improve the improver? Section 10.3.
//
// The body of the outer loop is the maker of the inner one: three numbers that
// say how it chooses its steps. Then we try both makers on problems that
// neither loop has seen.
#include <array>
#include <cmath>
#include <string>
#include <vector>

#include "sis/sis.hpp"

using Body = std::array<double, 3>;

struct Problem {                            // a function and its textbook start
    double (*f)(double);
    std::array<double, 4> start;
};

const std::vector<Problem> STUDY = {
    {[](double x) { return std::sin(x); }, {0, 1, 0, -1.0 / 6}},
    {[](double x) { return std::exp(-x); }, {1, -1, 1.0 / 2, -1.0 / 6}},
    {[](double x) { return std::log(1 + x); }, {0, 1, -1.0 / 2, 1.0 / 3}},
    {[](double x) { return std::sqrt(1 + x); }, {1, 1.0 / 2, -1.0 / 8, 1.0 / 16}}};
const std::vector<Problem> UNSEEN = {
    {[](double x) { return std::cos(x); }, {1, 0, -1.0 / 2, 0}},
    {[](double x) { return 1 / (1 + x); }, {1, -1, 1, -1}},
    {[](double x) { return std::atan(x); }, {0, 1, 0, -1.0 / 3}},
    {[](double x) { return std::exp(-x * x); }, {1, 0, -1, 0}}};

const Body ORIGINAL = {-6, -1, 0.5};        // smallest step, largest step (powers
                                            // of ten), how often to move together

// Run the inner loop; return the logarithm of the error after each try.
std::vector<double> inner(const Body& maker, const Problem& problem, std::uint64_t seed) {
    std::array<double, 41> x, y;
    for (int i = 0; i <= 40; i++) {
        x[i] = (40 - i) / 40.0;
        y[i] = problem.f(x[i]);
    }
    auto error = [&](const std::array<double, 4>& c) {
        double worst = 0;
        for (int i = 0; i <= 40; i++)
            worst = std::max(worst, std::abs(((c[3] * x[i] + c[2]) * x[i] + c[1]) * x[i]
                                             + c[0] - y[i]));
        return worst;
    };
    auto [low, high, together] = maker;
    sis::Rng rng(seed);
    auto body = problem.start;
    double best = error(body);
    std::vector<double> trail;
    for (int n = 0; n < 250; n++) {
        double size = std::pow(10, low + (high - low) * rng.unit());
        bool all = rng.unit() < together;
        std::size_t one = all ? 0 : rng.below(4);
        auto child = body;
        for (std::size_t i = 0; i < 4; i++)
            if (all || i == one) child[i] += size * rng.normal();
        if (double e = error(child); e < best) {
            body = child;
            best = e;
        }
        trail.push_back(std::log10(best));
    }
    return trail;
}

// Changes how the inner maker chooses its steps, blindly.
class Retune : public sis::Maker<Body> {
public:
    std::string suppose(const Body&, const std::string&, sis::Rng& rng) override {
        const Body sizes = {1, 0.5, 0.25};
        bool all = rng.unit() < 0.5;
        std::size_t one = all ? 0 : rng.below(3);
        for (std::size_t i = 0; i < 3; i++)
            by[i] = all || i == one ? rng.normal() * sizes[i] : 0;
        return sis::format("%+.2f %+.2f %+.2f", by[0], by[1], by[2]);
    }

    Body build(const Body& body, const std::string&) override {
        return {body[0] + by[0], body[1] + by[1], body[2] + by[2]};
    }

private:
    Body by{};
};

// The typical trail of a maker, on some problems and always the same seeds.
std::vector<double> typical(const Body& maker, const std::vector<Problem>& problems) {
    const int runs = 30;
    std::vector<double> mean(250);
    for (const Problem& problem : problems)
        for (int r = 0; r < runs; r++) {
            auto trail = inner(maker, problem, std::uint64_t(50000 + r));
            for (std::size_t i = 0; i < mean.size(); i++) mean[i] += trail[i];
        }
    for (double& m : mean) m /= double(problems.size() * runs);
    return mean;
}

int main() {
    sis::Intent<Body> intent = {
        "reach a smaller error with the same budget",
        {{"a sensible maker",
          [](const Body& b) {
              return -9 < b[0] && b[0] < b[1] && b[1] < 0 && 0 <= b[2] && b[2] <= 1;
          }}},
        {{"error", [](const Body& b, int round) {   // -3 is an error of 0.001
              return inner(b, STUDY[std::size_t(round) % 4], std::uint64_t(1000 + round)).back();
          }}}};
    Retune maker;
    Body improved = sis::Loop<Body>({intent, 48, 1.0}, {100 * 50}, sis::anywhere, maker,
                                    ORIGINAL).run();
    std::printf("original maker %s\n", sis::text(ORIGINAL).c_str());
    std::printf("improved maker (%.2f, %.2f, %.2f)\n", improved[0], improved[1], improved[2]);
    for (const auto& [title, problems] : {std::pair("studied", STUDY), {"never seen", UNSEEN}}) {
        auto old = typical(ORIGINAL, problems), now = typical(improved, problems);
        std::size_t same = 0;
        while (same < now.size() && now[same] > old.back()) same++;
        std::printf("%-10s  error after 250 attempts: %.5f -> %.5f;  "
                    "the old result is reached in %zu attempts\n", title,
                    std::pow(10, old.back()), std::pow(10, now.back()), same + 1);
    }
    sis::reason("10.3");
}
