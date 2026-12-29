// What happens to a program that nobody touches? Section 1.3.
//
// A body is a point, and the world is a point that wanders. One copy is left
// alone. The other one is given a blind loop.
#include <cmath>
#include <vector>

#include "sis/sis.hpp"

const int SIZE = 12;            // how many things about the world matter
const int DAYS = 2000, TRIES = 6;
const double DRIFT = 0.03;

using Point = std::vector<double>;

double fitness(const Point& body, const Point& world) {
    double apart = 0;
    for (int i = 0; i < SIZE; i++) apart += (body[i] - world[i]) * (body[i] - world[i]);
    return std::exp(-apart / SIZE);
}

int main() {
    sis::Rng rng(11);
    Point world(SIZE);
    for (double& w : world) w = rng.normal();
    Point frozen = world, alive = world;
    for (int day = 0; day < DAYS; day++) {
        for (double& w : world) w += DRIFT * rng.normal();      // the world moves
        for (int i = 0; i < TRIES; i++) {                       // the loop answers
            Point child = alive;
            std::size_t at = rng.below(SIZE);
            child[at] += 0.3 * rng.normal();
            if (fitness(child, world) > fitness(alive, world)) alive = child;
        }
        if (day % 250 == 0 || day == DAYS - 1)
            std::printf("day %5d   frozen %.2f   alive %.2f\n", day,
                        fitness(frozen, world), fitness(alive, world));
    }
    sis::reason("1.3");
}
