// How many multiplications does a blur need? Section 9.3.
//
// The body is a recipe of passes over the image. The judge never looks at a
// picture: it calculates how far any pixel of any image could move.
#include <algorithm>
#include <cmath>
#include <string>
#include <vector>

#include "sis/sis.hpp"

using Line = std::vector<double>;
using Grid = std::vector<Line>;

struct Pass {
    std::string name;       // "both", "across" or "down"
    Grid weights;           // nine lines of nine for "both", one line for the others
};
using Recipe = std::vector<Pass>;

double total(const Line& line) {
    double sum = 0;
    for (double v : line) sum += v;
    return sum;
}

Line scaled(Line line) {
    double whole = total(line);
    for (double& v : line) v /= whole;
    return line;
}

Line bell(int radius, double width) {
    Line line;
    for (int i = -radius; i <= radius; i++)
        line.push_back(std::exp(-(i * i) / (2 * width * width)));
    return scaled(line);
}

const Grid KERNEL = [] {                            // nine by nine, by the book
    Line row = bell(4, 1.4);
    Grid grid;
    for (double b : row) {
        grid.emplace_back();
        for (double a : row) grid.back().push_back(a * b);
    }
    return grid;
}();
const Recipe SEED = {{"both", KERNEL}};

std::string text(const Recipe& body) {
    std::vector<std::string> passes;
    for (const Pass& pass : body) {
        std::vector<std::string> lines;
        for (const Line& line : pass.weights) lines.push_back(sis::tuple(line));
        std::string all = sis::join(lines, ", ");
        passes.push_back("('" + pass.name + "', " + (pass.name == "both" ? "(" + all + ")" : all) + ")");
    }
    return "(" + sis::join(passes, ", ") + (passes.size() == 1 ? ",)" : ")");
}

// Apply one pass of the recipe to a grid.
Grid spread(const Grid& grid, const Pass& pass) {
    Grid rows = pass.weights;
    if (pass.name == "down") {
        rows.clear();
        for (double w : pass.weights[0]) rows.push_back({w});
    }
    Grid out(grid.size() + rows.size() - 1, Line(grid[0].size() + rows[0].size() - 1));
    for (std::size_t y = 0; y < grid.size(); y++)
        for (std::size_t x = 0; x < grid[0].size(); x++)
            for (std::size_t j = 0; j < rows.size(); j++)
                for (std::size_t i = 0; i < rows[0].size(); i++)
                    out[y + j][x + i] += grid[y][x] * rows[j][i];
    return out;
}

// Levels of 255 by which any pixel of any image could differ.
double worst_change(const Recipe& body) {
    Grid grid = {{1.0}};                            // a single white dot
    for (const Pass& pass : body) grid = spread(grid, pass);
    int size = int(KERNEL.size()), h = int(grid.size()), w = int(grid[0].size());
    int top = (h - size) >> 1, left = (w - size) >> 1;
    double moved = 0;
    for (int y = std::min(0, top); y < std::max(h, top + size); y++)
        for (int x = std::min(0, left); x < std::max(w, left + size); x++) {
            int j = y - top, i = x - left;
            double now = 0 <= y && y < h && 0 <= x && x < w ? grid[y][x] : 0;
            double old = 0 <= j && j < size && 0 <= i && i < size ? KERNEL[j][i] : 0;
            moved += std::abs(now - old);
        }
    return 255 * moved;
}

// Per pixel of the image.
int multiplications(const Recipe& body) {
    std::size_t count = 0;
    for (const Pass& pass : body) count += pass.weights.size() * pass.weights[0].size();
    return int(count);
}

// Knows five things one can do to a recipe, not which of them is wise.
class Cook : public sis::Maker<Recipe> {
public:
    std::string suppose(const Recipe& body, const std::string&, sis::Rng& rng) override {
        dice = &rng;
        what = rng.pick(std::vector<std::string>{"split", "trim", "nudge", "drop", "merge"});
        at = rng.below(body.size());
        return what + " pass " + std::to_string(at + 1);
    }

    Recipe build(const Recipe& parent, const std::string&) override {
        Recipe body = parent;
        bool both = body[at].name == "both";
        Line line = body[at].weights[0];
        if (what == "split" && both) {
            Line across(line.size()), down;
            for (const Line& row : body[at].weights) {
                down.push_back(total(row));
                for (std::size_t i = 0; i < row.size(); i++) across[i] += row[i];
            }
            body[at] = {"across", {across}};
            body.insert(body.begin() + std::ptrdiff_t(at) + 1, {"down", {down}});
        } else if (what == "trim" && !both && line.size() > 2) {
            body[at].weights = {scaled({line.begin() + 1, line.end() - 1})};
        } else if (what == "nudge" && !both) {
            std::size_t i = dice->below(line.size());
            line[i] += 0.003 * dice->normal();
            line[line.size() - 1 - i] = line[i];
            body[at].weights = {scaled(line)};
        } else if (what == "drop" && body.size() > 1) {
            body.erase(body.begin() + std::ptrdiff_t(at));
        } else if (what == "merge" && body.size() > 1) {
            std::swap(body[at], body[(at ? at : body.size()) - 1]);
        }
        return body;
    }

private:
    sis::Rng* dice = nullptr;
    std::string what;
    std::size_t at = 0;
};

// `allowed`: how many levels of 255 a pixel may change, at the very most.
Recipe run(double allowed, int cycles = 1500) {
    sis::Intent<Recipe> intent = {
        "the same blur, cheaper",
        {{"something is left", [](const Recipe& b) { return !b.empty(); }},
         {sis::format("no pixel moves by more than %g", allowed),
          [=](const Recipe& b) { return worst_change(b) <= allowed; }}},
        {{"multiplications", [](const Recipe& b, int) { return multiplications(b); }},
         {"worst change", [](const Recipe& b, int) { return 1 + worst_change(b); }, 0.01}}};
    Cook maker;
    return sis::Loop<Recipe>({intent}, {cycles * 5}, sis::anywhere, maker, SEED).run();
}

int main() {
    std::printf("by the book: %d multiplications per pixel\n", multiplications(SEED));
    std::puts("allowed change   multiplications   proven worst change   passes");
    for (double allowed : {0.5, 1.0, 2.0, 4.0, 8.0, 16.0, 32.0}) {
        Recipe body = run(allowed);
        std::printf("%9.1f        %6d   %15.2f            %zu\n", allowed,
                    multiplications(body), worst_change(body), body.size());
    }
    sis::reason("9.3");
}
