// The ledger: one line per attempt, append only, chained by hash.
//
//     n <tab> mark <tab> parent <tab> child <tab> gain <tab> cost <tab> why <tab> link
//
// mark is one of   =  genesis    +  accepted    -  rejected
//                  !  broke an invariant or left the boundary
//                  <  rollback   z  rest
//
// The format is the one of python/sis/ledger.py: every version shares it.
#pragma once
#include <cstdint>
#include <cstdlib>
#include <filesystem>
#include <fstream>
#include <stdexcept>
#include <string>
#include <vector>

#include "sha256.hpp"
#include "text.hpp"

namespace sis {

// Bodies are known by their content, never by a version number.
template <class Body> std::string name(const Body& body) {
    return digest(text(body)).substr(0, 12);
}

struct Entry {
    std::int64_t n;
    char mark;
    std::string parent, child;
    double gain;
    std::int64_t cost;
    std::string why, link;
};

class Ledger {
public:
    std::vector<std::string> lines;

    Ledger() = default;

    // Open a ledger, or start one. A broken chain is an error, not a warning.
    explicit Ledger(std::filesystem::path place) : path(std::move(place)) {
        std::ifstream file(path, std::ios::binary);
        if (std::filesystem::is_directory(path) || (!file && std::filesystem::exists(path)))
            throw std::runtime_error("the ledger cannot be read");
        for (std::string line; std::getline(file, line);) {
            if (!line.empty() && line.back() == '\r') line.pop_back();
            lines.push_back(line);
        }
        verify();
    }

    std::string last_link() const {
        if (lines.empty()) return std::string(16, '0');
        return lines.back().substr(lines.back().rfind('\t') + 1);
    }

    // The past seeds the future: any loop can be replayed from here.
    std::uint64_t seed() const {
        return std::strtoull(last_link().c_str(), nullptr, 16);
    }

    // Write one attempt down: what happened to which child of which parent.
    void remember(char mark, const std::string& parent, const std::string& child,
                  double gain, std::int64_t cost, const std::string& why) {
        std::string line = join({std::to_string(lines.size()),
                                 std::string(1, mark), parent, child,
                                 format("%+.6f", gain), std::to_string(cost),
                                 join(words(why), " ")}, "\t");
        line += "\t" + digest(last_link() + "\n" + line).substr(0, 16);
        if (!path.empty()) {
            std::ofstream file(path, std::ios::binary | std::ios::app);
            file << line << '\n' << std::flush;
            if (!file) throw std::runtime_error("the ledger cannot be written");
        }
        lines.push_back(line);
    }

    Entry entry(std::size_t n) const {
        std::vector<std::string> part(1);
        for (char c : lines[n])
            if (c == '\t') part.emplace_back();
            else part.back() += c;
        if (part.size() != 8 || part[1].size() != 1)
            throw std::runtime_error("not an entry: " + lines[n]);
        return {std::atoll(part[0].c_str()), part[1][0], part[2], part[3],
                std::strtod(part[4].c_str(), nullptr),
                std::atoll(part[5].c_str()), part[6], part[7]};
    }

    std::vector<Entry> entries() const {
        std::vector<Entry> out;
        for (std::size_t n = 0; n < lines.size(); n++) out.push_back(entry(n));
        return out;
    }

    // The name of the body that should be alive now.
    std::string current() const {
        for (std::size_t n = lines.size(); n-- > 0;)
            if (Entry e = entry(n); e.mark == '=' || e.mark == '+' || e.mark == '<')
                return e.child;
        return "";
    }

    // Has this exact step been refused, or taken and then undone?
    bool tried(const std::string& parent, const std::string& child) const {
        for (const Entry& e : entries())
            if (((e.mark == '-' || e.mark == '!') && e.parent == parent && e.child == child)
                || (e.mark == '<' && e.child == parent && e.parent == child))
                return true;
        return false;
    }

    // Recompute every link. One altered byte breaks the chain.
    void verify() const {
        std::string link(16, '0');
        for (std::size_t n = 0; n < lines.size(); n++) {
            auto cut = lines[n].rfind('\t');
            link = digest(link + "\n" + lines[n].substr(0, cut)).substr(0, 16);
            if (cut == std::string::npos || lines[n].substr(cut + 1) != link)
                throw std::runtime_error("ledger broken at entry " + std::to_string(n));
        }
    }

private:
    std::filesystem::path path;
};

}  // namespace sis
