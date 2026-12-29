// Makers: anything that proposes. The loop never needs to trust them.
#pragma once
#include <algorithm>
#include <cstdint>
#include <memory>
#include <string>
#include <utility>
#include <vector>

#include "rng.hpp"

namespace sis {

// Two movements of the loop live here: suppose and build.
template <class Body> class Maker {
public:
    std::int64_t cost = 1;

    virtual ~Maker() = default;
    virtual std::string suppose(const Body& body, const std::string& aim, Rng& rng) = 0;
    virtual Body build(const Body& body, const std::string& idea) = 0;
};

// Many makers, one budget. Each one is hired in proportion to what it has
// earned per unit spent, and nobody is ever fired completely.
template <class Body> class Portfolio : public Maker<Body> {
public:
    explicit Portfolio(std::vector<std::shared_ptr<Maker<Body>>> all, double curiosity = 0.1)
        : makers(std::move(all)), curiosity(curiosity),
          earned(makers.size(), 1.0), spent(makers.size(), 1.0) {}

    std::vector<double> share() const {
        std::vector<double> worth;
        double whole = 0;
        for (std::size_t i = 0; i < makers.size(); i++) {
            worth.push_back(earned[i] / spent[i]);
            whole += worth[i];
        }
        for (double& w : worth)
            w = curiosity / double(makers.size()) + (1 - curiosity) * w / whole;
        return worth;
    }

    std::string suppose(const Body& body, const std::string& aim, Rng& rng) override {
        double ticket = rng.unit();
        auto shares = share();
        for (now = 0; now + 1 < shares.size(); now++)
            if ((ticket -= shares[now]) < 0) break;
        std::string idea = makers[now]->suppose(body, aim, rng);
        this->cost = makers[now]->cost;
        return idea;
    }

    Body build(const Body& body, const std::string& idea) override {
        return makers[now]->build(body, idea);
    }

    // Old success fades, so a maker has to keep earning its place.
    void reward(double gain, double cost, double memory = 0.98) {
        for (double& e : earned) e *= memory;
        for (double& s : spent) s = std::max(s * memory, 1.0);
        earned[now] += std::max(gain, 0.0);
        spent[now] += cost;
    }

private:
    std::vector<std::shared_ptr<Maker<Body>>> makers;
    double curiosity;
    std::vector<double> earned, spent;
    std::size_t now = 0;
};

}  // namespace sis
