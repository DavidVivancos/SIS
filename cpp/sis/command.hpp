// Hires any external program as the maker: a search tool, a compiler, a
// language model, a colleague behind a script, or whatever comes next.
//
// The program receives one JSON object on its standard input,
//     {"body": ..., "aim": ..., "seed": ...}
// and answers with one JSON object on its standard output,
//     {"child": ..., "why": ..., "cost": ...}
//
// Here a body is a text. It needs a POSIX system: Linux, macOS or similar.
#pragma once
#include <csignal>
#include <cstdio>
#include <chrono>
#include <map>
#include <stdexcept>
#include <string>
#include <thread>
#include <utility>
#include <vector>

#include <sys/wait.h>
#include <unistd.h>

#include "maker.hpp"
#include "text.hpp"

namespace sis {

// Just enough JSON for one flat object of texts and numbers.
namespace json {

using Object = std::map<std::string, std::string>;

inline std::string quote(const std::string& text) {
    std::string out = "\"";
    for (char c : text)
        if (c == '"' || c == '\\') out += {'\\', c};
        else if ((unsigned char)c < 0x20) out += format("\\u%04x", c);
        else out += c;
    return out + "\"";
}

class Reader {
public:
    explicit Reader(const std::string& text) : text(text) {}

    Object object() {
        Object out;
        expect('{');
        for (char sign = peek(); sign != '}'; sign = peek()) {
            if (!out.empty()) expect(',');
            std::string key = string();
            expect(':');
            out[key] = peek() == '"' ? string() : plain();
        }
        return out;
    }

private:
    const std::string& text;
    std::size_t at = 0;

    char take() {
        if (at >= text.size()) throw std::runtime_error("the JSON ends too early");
        return text[at++];
    }

    char peek() {
        while (std::isspace((unsigned char)take())) {}
        return text[--at];
    }

    void expect(char c) {
        if (peek() != c) throw std::runtime_error("this is not the JSON we expect");
        at++;
    }

    std::string plain() {           // a number, true, false or null
        std::size_t from = at;
        while (at < text.size() && !std::isspace((unsigned char)text[at])
               && text[at] != ',' && text[at] != '}') at++;
        std::string word = text.substr(from, at - from);
        if (word.empty() || word[0] == '[' || word[0] == '{')
            throw std::runtime_error("only texts and numbers");
        return word;
    }

    unsigned code() {
        std::string four = {take(), take(), take(), take()};
        return unsigned(std::stoul(four, nullptr, 16));
    }

    std::string string() {
        std::string out;
        expect('"');
        for (char c = take(); c != '"'; c = take()) {
            if (c != '\\') { out += c; continue; }
            c = take();
            if (auto known = std::string("bfnrt").find(c); known != std::string::npos) {
                out += "\b\f\n\r\t"[known];
            } else if (c != 'u') {
                out += c;
            } else {
                unsigned u = code();
                if (u >= 0xD800 && u < 0xDC00 && take() == '\\' && take() == 'u')
                    u = 0x10000 + ((u - 0xD800) << 10) + (code() - 0xDC00);
                if (u < 0x80) out += char(u);
                else if (u < 0x800) out += {char(0xC0 | u >> 6), char(0x80 | (u & 63))};
                else if (u < 0x10000)
                    out += {char(0xE0 | u >> 12), char(0x80 | (u >> 6 & 63)),
                            char(0x80 | (u & 63))};
                else
                    out += {char(0xF0 | u >> 18), char(0x80 | (u >> 12 & 63)),
                            char(0x80 | (u >> 6 & 63)), char(0x80 | (u & 63))};
            }
        }
        return out;
    }
};

}  // namespace json

class CommandMaker : public Maker<std::string> {
public:
    explicit CommandMaker(std::vector<std::string> command, int timeout = 600)
        : command(std::move(command)), timeout(timeout) {}

    std::string suppose(const std::string& body, const std::string& aim, Rng& rng) override {
        std::string question = "{\"body\": " + json::quote(body)
            + ", \"aim\": " + (aim.empty() ? "null" : json::quote(aim))
            + ", \"seed\": " + std::to_string(rng.next()) + "}\n";
        try {
            std::string reply = ask(question);
            answer = json::Reader(reply).object();
            double price = answer.count("cost") ? std::stod(answer["cost"]) : 1;
            if (!(std::abs(price) < 1e15)) throw std::runtime_error("nobody costs that");
            cost = std::max<std::int64_t>(1, std::int64_t(price));
        } catch (const std::exception&) {       // late, broken, lying or gone
            answer = {{"why", "the maker gave no answer"}};
            cost = 1;
        }
        return answer["why"];
    }

    std::string build(const std::string& body, const std::string&) override {
        return answer.count("child") ? answer["child"] : body;
    }

private:
    static constexpr std::size_t LIMIT = 1 << 26;   // no answer needs more bytes
    std::vector<std::string> command;
    int timeout;                                // in seconds
    json::Object answer;

    std::string ask(const std::string& question) const {
        struct Paper {                          // a file that nobody else sees
            std::FILE* file = std::tmpfile();
            ~Paper() { if (file) std::fclose(file); }
        } in, out;
        if (!in.file || !out.file) throw std::runtime_error("no paper to write on");
        std::fwrite(question.data(), 1, question.size(), in.file);
        std::rewind(in.file);
        std::vector<char*> words;
        for (const auto& word : command) words.push_back(const_cast<char*>(word.c_str()));
        words.push_back(nullptr);

        pid_t worker = fork();
        if (worker < 0) throw std::runtime_error("nobody to ask");
        if (worker == 0) {
            setpgid(0, 0);                      // whoever it calls goes with it
            dup2(fileno(in.file), STDIN_FILENO);
            dup2(fileno(out.file), STDOUT_FILENO);
            execvp(words[0], words.data());
            _exit(127);
        }
        using Clock = std::chrono::steady_clock;
        auto end = Clock::now() + std::chrono::seconds(timeout);
        while (waitpid(worker, nullptr, WNOHANG) == 0) {
            if (Clock::now() > end) {
                kill(-worker, SIGKILL);
                waitpid(worker, nullptr, 0);
                throw std::runtime_error("late");
            }
            std::this_thread::sleep_for(std::chrono::milliseconds(1));
        }
        std::string reply;
        std::rewind(out.file);
        for (int c; (c = std::fgetc(out.file)) != EOF;) {
            reply += char(c);
            if (reply.size() > LIMIT) throw std::runtime_error("too long");
        }
        return reply;
    }
};

}  // namespace sis
