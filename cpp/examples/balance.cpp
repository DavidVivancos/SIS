// What does the robot learn if its exam is perfect? Section 9.5.
//
// The body is two numbers: how strongly the ankles answer to the lean, and how
// strongly to the speed of the fall. The same loop learns twice, in one perfect
// world and in many imperfect ones. Then both meet robots they have never seen.
#include <algorithm>
#include <array>
#include <cmath>
#include <deque>
#include <vector>

#include "sis/sis.hpp"

using Body = std::array<double, 2>;

const double DT = 0.01, GRAVITY = 9.81, FALL = 3.0;
const int STEPS = 250;
const Body SEED = {800, 150};                   // what an engineer wrote by hand
const std::vector<double> SHAKE = [] {
    std::vector<double> shake;
    for (std::uint64_t i = 0; i < 997; i++) shake.push_back(sis::Rng(i).normal());
    return shake;
}();

struct Place {                                  // a robot, and the world around it
    double mass = 60, height = 0.90;
    int delay = 0;                              // in steps
    double noise = 0, strength = 280;           // of the sensors, of the ankles
};

// The same robot after a year of real life, or its cousin.
Place somewhere(sis::Rng& rng, double spread = 1) {
    auto about = [&](double value, double share) {
        return value * (1 + share * spread * (2 * rng.unit() - 1));
    };
    Place place;
    place.mass = about(60, 0.15);
    place.height = about(0.90, 0.10);
    place.delay = 1 + int(rng.below(8));
    place.noise = 0.006 * rng.unit() * spread;
    place.strength = about(280, 0.10);
    return place;
}

// Seconds times radians away from upright; a fall costs a lot.
double sway(const Body& body, double push, const Place& place, std::size_t seed) {
    auto [stiff, damp] = body;
    double lean = 0, speed = push, swayed = 0;
    std::deque<double> waiting(std::size_t(place.delay), 0.0);
    for (std::size_t k = 0; k < STEPS; k++) {
        double shake = place.noise * SHAKE[(seed + 7 * k) % 997];
        double order = stiff * (lean + shake) + damp * (speed + 8 * shake);
        waiting.push_back(std::min(std::max(order, -place.strength), place.strength));
        speed += DT * (GRAVITY / place.height * std::sin(lean)
                       - waiting.front() / (place.mass * place.height * place.height));
        waiting.pop_front();
        lean += DT * speed;
        swayed += std::abs(lean) * DT;
        if (std::abs(lean) > 0.4) return FALL;  // on the floor
    }
    return swayed;
}

class Turn : public sis::Maker<Body> {
public:
    std::string suppose(const Body&, const std::string&, sis::Rng& rng) override {
        for (double& b : by) b = rng.unit() < 0.7 ? std::exp(0.4 * rng.normal()) : 1;
        return sis::format("x%.2f x%.2f", by[0], by[1]);
    }

    Body build(const Body& body, const std::string&) override {
        return {body[0] * by[0], body[1] * by[1]};
    }

private:
    Body by{};
};

Body learn(const std::vector<Place>& places) {
    auto of = [&](const Body& body, int round) {
        double sum = 0;
        for (std::size_t i = 0; std::size_t(round) + 4 * i < places.size(); i++)
            for (double push : {0.15, 0.30, 0.45})
                sum += sway(body, push, places[std::size_t(round) + 4 * i], 31 * i);
        return sum;
    };
    sis::Intent<Body> intent = {
        "stay on two feet and sway as little as possible",
        {{"no wild orders",
          [](const Body& b) { return 0 < b[0] && b[0] < 5e4 && 0 < b[1] && b[1] < 2e4; }}},
        {{"sway", of}}};
    Turn maker;
    return sis::Loop<Body>({intent, 4}, {400 * 6}, sis::anywhere, maker, SEED).run();
}

double average_sway(const Body& body, const std::vector<Place>& places) {
    double sum = 0;
    for (std::size_t i = 0; i < places.size(); i++) sum += sway(body, 0.3, places[i], 13 * i);
    return sum / double(places.size());
}

double on_the_floor(const Body& body, double push, const std::vector<Place>& places) {
    double falls = 0;
    for (std::size_t i = 0; i < places.size(); i++)
        falls += sway(body, push, places[i], 13 * i) == FALL;
    return falls / double(places.size());
}

int main() {
    sis::Rng rng(2);
    std::vector<Place> perfect(4), many, unseen;        // forty robots nobody has seen
    for (int i = 0; i < 16; i++) many.push_back(somewhere(rng));
    for (int i = 0; i < 40; i++) unseen.push_back(somewhere(rng, 1.3));

    std::puts("                               sway          sway     falls after a push of");
    std::puts("                               on paper    unseen     0.2   0.5   0.8");
    for (const auto& [title, body] : {std::pair("written by hand", SEED),
                                      {"judged in one perfect world", learn(perfect)},
                                      {"judged in many worlds", learn(many)}}) {
        std::printf("%-28s   %.4f      %.4f    ", title, average_sway(body, perfect),
                    average_sway(body, unseen));
        for (double push : {0.2, 0.5, 0.8})
            std::printf("%3.0f%%  ", 100 * on_the_floor(body, push, unseen));
        std::printf(" (%.0f, %.0f)\n", body[0], body[1]);
    }
    sis::reason("9.5");
}
