// The loop: seven movements, always in this order.
#pragma once
#include <cstdint>
#include <functional>
#include <map>
#include <stdexcept>
#include <string>
#include <utility>

#include "budget.hpp"
#include "judge.hpp"
#include "ledger.hpp"
#include "maker.hpp"
#include "rng.hpp"

namespace sis {

// Intent, judge, budget and boundary are given; the maker is hired; the body
// and the ledger are grown.
template <class Body> class Loop {
public:
    using Boundary = std::function<bool(const Body& old, const Body& now)>;

    Judge<Body> judge;                      // given, with the intent inside
    Budget budget;                          // given
    Boundary boundary;                      // given
    Maker<Body>& maker;                     // hired
    Body body;                              // grown
    Ledger ledger;                          // grown
    std::map<std::string, Body> shelf;      // every body that entered, by name

    // Where to look, and what to look for. Without them, there is one place.
    std::function<std::string(const Body&)> sense;
    std::function<std::string(const std::string& facts, const Ledger&, Rng&)> diagnose;

    Loop(Judge<Body> judge, Budget budget, Boundary boundary, Maker<Body>& maker,
         Body seed, Ledger ledger = {})
        : judge(std::move(judge)), budget(budget), boundary(std::move(boundary)),
          maker(maker), body(std::move(seed)), ledger(std::move(ledger)) {
        shelf.emplace(name(body), body);
        if (this->ledger.lines.empty())
            this->ledger.remember('=', std::string(12, '-'), name(body), 0, 0,
                                  this->judge.intent.purpose);
        else if (this->ledger.current() != name(body))      // somebody touched it
            throw std::runtime_error("this is not the body that the ledger knows");
    }

    // One turn. Returns false when it is time to rest.
    bool cycle() {
        if (!budget.allows()) return false;                         // stasis
        Rng rng(ledger.seed());
        std::string facts = sense ? sense(body) : "";               // 1 sense
        std::string aim = diagnose ? diagnose(facts, ledger, rng) : "";  // 2 diagnose
        std::string idea = maker.suppose(body, aim, rng);           // 3 suppose
        Body child = maker.build(body, idea);                       // 4 build
        Proof proof = boundary(body, child)
                          ? judge.challenge(child, body)            // 5 challenge
                          : Proof{'!', 0, 0, "left the boundary"};
        std::string parent = name(body), newborn = name(child);
        if (proof.accepted()) {                                     // 6 decide
            shelf.emplace(newborn, child);
            body = std::move(child);
        }
        std::int64_t cost = maker.cost + proof.cost;
        budget.spend(cost);
        ledger.remember(proof.mark, parent, newborn, proof.gain, cost,
                        idea + " " + proof.why);                    // 7 remember
        return true;
    }

    const Body& run() {
        while (cycle()) {}
        return body;
    }

    // The way back: return to the parent of the current body.
    bool back(const std::string& why) {
        std::string here = name(body);
        for (std::size_t n = ledger.lines.size(); n-- > 0;) {
            Entry e = ledger.entry(n);
            if (e.mark != '+' || e.child != here) continue;
            auto parent = shelf.find(e.parent);
            if (parent == shelf.end()) return false;                // it was not kept
            budget.spend(1);                                        // from the reserve
            ledger.remember('<', here, e.parent, -e.gain, 1, why);
            body = parent->second;
            return true;
        }
        return false;                                               // born this way
    }
};

// The widest boundary there is.
inline constexpr auto anywhere = [](const auto&, const auto&) { return true; };

}  // namespace sis
