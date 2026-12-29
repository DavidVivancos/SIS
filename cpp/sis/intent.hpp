// The intent: why the software exists, what may never break, and what may
// always get better.
#pragma once
#include <cmath>
#include <functional>
#include <string>
#include <utility>
#include <vector>

namespace sis {

// Something that must hold in every body that ever runs.
template <class Body> struct Invariant {
    std::string name;
    std::function<bool(const Body&)> holds;
};

// An invariant taken from the present: no worse than today. The limit is
// fixed once, from the body of today.
template <class Body>
Invariant<Body> keep(const std::string& name, std::function<double(const Body&)> of,
                     const Body& today, double slack = 0) {
    double limit = of(today) * (1 + slack);
    return {"keep " + name,
            [of = std::move(of), limit](const Body& body) { return of(body) <= limit; }};
}

// Something that may get better. `of(body, round)` returns a number.
template <class Body> struct Measure {
    std::string name;
    std::function<double(const Body&, int)> of;
    double weight = 1;
    bool more = false;      // what is better: less, or more?

    // Relative improvement: +0.10 means ten per cent better.
    double gain(double old, double now) const {
        double change = more ? now - old : old - now;
        return old != 0 ? change / std::abs(old) : change;
    }
};

template <class Body> struct Intent {
    std::string purpose;
    std::vector<Invariant<Body>> invariants;
    std::vector<Measure<Body>> measures;
};

}  // namespace sis
