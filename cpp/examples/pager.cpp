// Which page should leave the memory? Section 9.2.
//
// The body is three numbers that score every page. The judge replays recorded
// traces. The rule of Belady, which knows the future, is there to compare.
#include <algorithm>
#include <array>
#include <cmath>
#include <unordered_map>
#include <vector>

#include "sis/sis.hpp"

using Body = std::array<double, 3>;
using Trace = std::vector<int>;

const std::size_t FRAMES = 48;
const Body FIFO = {1, 0, 0}, LRU = {0, 1, 0};           // age, idle time, use count

// A few hot pages, a long tail, and now and then somebody reads a file.
Trace workload(std::uint64_t seed, std::size_t length = 5000) {
    sis::Rng rng(seed);
    Trace trace, hot(36);
    int scan = 0;
    for (int& page : hot) page = int(rng.below(1000));
    while (trace.size() < length) {
        if (scan) trace.push_back(5000 + scan--);
        else if (rng.unit() < 0.004) scan = 60 + int(rng.below(80));
        else if (rng.unit() < 0.85)
            trace.push_back(hot[std::size_t(double(hot.size()) * std::pow(rng.unit(), 1.6))]);
        else trace.push_back(int(rng.below(1000)));
        if (rng.unit() < 0.002) {                       // habits change
            int page = int(rng.below(1000));
            hot[rng.below(hot.size())] = page;
        }
    }
    return trace;
}

struct Page { int number; double born, seen, uses; };

// Evict the page with the highest score.
int misses(const Body& body, const Trace& trace) {
    auto [age, idle, uses] = body;
    std::vector<Page> held;
    int count = 0;
    for (std::size_t i = 0; i < trace.size(); i++) {
        double now = double(i);
        auto page = std::find_if(held.begin(), held.end(),
                                 [&](const Page& p) { return p.number == trace[i]; });
        if (page != held.end()) {
            page->seen = now;
            page->uses++;
            continue;
        }
        count++;
        if (held.size() >= FRAMES) {
            std::size_t worst = 0;
            double highest = -INFINITY;
            for (std::size_t k = 0; k < held.size(); k++) {
                const Page& p = held[k];
                double score = age * (now - p.born) + idle * (now - p.seen) - uses * p.uses;
                if (score > highest) highest = score, worst = k;
            }
            held.erase(held.begin() + std::ptrdiff_t(worst));
        }
        held.push_back({trace[i], now, now, 1});
    }
    return count;
}

// The page needed furthest in the future leaves. No real system can.
int belady(const Trace& trace) {
    std::vector<std::size_t> nexts(trace.size());
    std::unordered_map<int, std::size_t> later, held;
    for (std::size_t i = trace.size(); i-- > 0;) {
        nexts[i] = later.count(trace[i]) ? later[trace[i]] : 1'000'000'000;
        later[trace[i]] = i;
    }
    int count = 0;
    for (std::size_t i = 0; i < trace.size(); i++) {
        if (!held.count(trace[i])) {
            count++;
            if (held.size() >= FRAMES)
                held.erase(std::max_element(held.begin(), held.end(), [](auto& a, auto& b) {
                    return a.second < b.second;
                }));
        }
        held[trace[i]] = nexts[i];
    }
    return count;
}

template <class Rule> double rate(Rule misses, const std::vector<Trace>& traces) {
    double count = 0, length = 0;
    for (const Trace& trace : traces) {
        count += misses(trace);
        length += double(trace.size());
    }
    return count / length;
}

// Turns one of three knobs, blindly.
class Turn : public sis::Maker<Body> {
public:
    std::string suppose(const Body&, const std::string&, sis::Rng& rng) override {
        at = rng.below(3);
        by = std::pow(10, 3 * rng.unit() - 2);
        by *= rng.normal();
        return sis::format("knob %zu by %+.3f", at, by);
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

int main() {
    std::vector<Trace> seen, hidden;
    for (int s : {1, 2, 3}) seen.push_back(workload(s));            // what the loop may study
    for (int s = 100; s < 110; s++) hidden.push_back(workload(s));  // what it never sees

    sis::Intent<Body> intent = {
        "keep the pages that will be needed",
        {{"three numbers per page, no more", [](const Body& b) { return b.size() == 3; }}},
        {{"misses", [&](const Body& b, int round) { return misses(b, seen[round]); }}}};
    Turn maker;
    sis::Loop<Body> loop({intent, 3, 0, 0.0005}, {150 * 5}, sis::anywhere, maker, FIFO);
    loop.run();

    auto print = [&](const char* title, const Body& body, const std::string& rest = "") {
        auto rule = [&](const Trace& trace) { return misses(body, trace); };
        std::printf("  %-21s %.1f%%%s\n", title, 100 * rate(rule, hidden), rest.c_str());
    };
    std::puts("miss rate on traces the loop never saw");
    print("first in, first out", FIFO);
    print("least recently used", LRU);
    Body rounded;
    for (std::size_t i = 0; i < 3; i++) rounded[i] = std::round(100 * loop.body[i]) / 100;
    print("the loop's own rule", loop.body, "   " + sis::text(rounded));
    std::printf("  %-21s %.1f%%\n", "knowing the future", 100 * rate(belady, hidden));
    sis::reason("9.2");
}
