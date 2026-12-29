// How bodies and numbers are written down. A ledger is made of bytes, so
// every language has to write them in the same way.
#pragma once
#include <array>
#include <cctype>
#include <cmath>
#include <cstddef>
#include <cstdio>
#include <cstdlib>
#include <string>
#include <vector>

namespace sis {

// printf, but into a string.
template <class... Values>
std::string format(const char* form, Values... values) {
    int size = std::snprintf(nullptr, 0, form, values...);
    std::string out(std::size_t(size), ' ');
    std::snprintf(out.data(), out.size() + 1, form, values...);
    return out;
}

// The shortest number that is exactly this one: 0.1, 3.0, 1e-07.
inline std::string repr(double x) {
    if (!std::isfinite(x)) return x != x ? "nan" : x < 0 ? "-inf" : "inf";
    std::string all;
    for (int size = 14; size <= 16; size++) {
        all = format("%.*e", size, x);
        if (std::strtod(all.c_str(), nullptr) == x) break;
    }
    std::string sign = std::signbit(x) ? "-" : "", digits;
    int power = std::atoi(all.c_str() + all.find('e') + 1);
    for (char c : all.substr(0, all.find('e')))
        if (std::isdigit((unsigned char)c)) digits += c;
    while (digits.size() > 1 && digits.back() == '0') digits.pop_back();

    if (power < -4 || power >= 16) {
        std::string rest = digits.size() > 1 ? "." + digits.substr(1) : "";
        return sign + digits[0] + rest + format("e%+03d", power);
    }
    if (power < 0) return sign + "0." + std::string(-power - 1, '0') + digits;
    while (digits.size() < std::size_t(power) + 2) digits += '0';
    return sign + digits.insert(std::size_t(power) + 1, ".");
}

// Several numbers in a row: (1.0, 0.5)
template <class Numbers> std::string tuple(const Numbers& numbers) {
    std::string out = "(";
    for (double x : numbers) out += repr(x) + ", ";
    if (numbers.size() == 1) out.pop_back();
    else if (numbers.size() > 1) out.resize(out.size() - 2);
    return out + ")";
}

// The text of a body gives it its name. Write one more of these functions
// for every new kind of body, next to the body.
inline std::string text(const std::string& body) { return body; }
inline std::string text(double body) { return repr(body); }
inline std::string text(long long body) { return std::to_string(body); }
template <std::size_t N>
std::string text(const std::array<double, N>& body) { return tuple(body); }

// Words separated by one space, whatever there was between them.
inline std::vector<std::string> words(const std::string& text) {
    std::vector<std::string> out;
    bool inside = false;
    for (char c : text) {
        bool space = std::isspace((unsigned char)c);
        if (!space && !inside) out.emplace_back();
        if (!space) out.back() += c;
        inside = !space;
    }
    return out;
}

inline std::string join(const std::vector<std::string>& parts,
                        const std::string& between) {
    std::string out;
    for (std::size_t i = 0; i < parts.size(); i++)
        out += (i ? between : "") + parts[i];
    return out;
}

}  // namespace sis
