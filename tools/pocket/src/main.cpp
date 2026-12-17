// gemstock-pocket: find any stone by its code, offline, from a Gemstock CSV export.

#include <cstdlib>
#include <cstring>
#include <iostream>
#include <string>
#include <vector>

#include "pocket/code_index.hpp"
#include "pocket/format.hpp"
#include "pocket/stone.hpp"

#ifdef _WIN32
#include <io.h>
#define POCKET_ISATTY(fd) _isatty(fd)
#else
#include <unistd.h>
#define POCKET_ISATTY(fd) isatty(fd)
#endif

namespace {

const char* const kUsage =
    "gemstock-pocket: find any stone by its code, offline.\n"
    "\n"
    "Usage:\n"
    "  gemstock-pocket STONES.csv              type codes, see each stone at once\n"
    "  gemstock-pocket STONES.csv --find CODE  show one stone and exit\n"
    "  gemstock-pocket STONES.csv --summary    stones, carats and value in hand\n"
    "\n"
    "STONES.csv is the export from the app: Inventory, then Export CSV.\n"
    "Codes match without caring about case, spaces or separators: bs 0001 finds BS-0001.\n"
    "Add --no-color for plain text.\n";

const char* const kHelp =
    "  Type a code (or its first letters) and press Enter.\n"
    "  :s  summary of stones in hand\n"
    "  :q  quit\n";

void show(const pocket::CodeIndex& index, const std::string& typed, bool color) {
    if (const auto* stone = index.find(typed)) {
        std::cout << pocket::stone_card(*stone, color) << '\n';
        return;
    }
    const auto matches = index.starting_with(typed, 12);
    if (matches.empty()) {
        std::cout << "  No stone with code " << typed << ".\n\n";
        return;
    }
    std::cout << "  " << matches.size() << (matches.size() == 12 ? "+" : "") << " codes start with " << typed
              << ":\n";
    for (const auto* s : matches) {
        std::cout << "    " << s->code << "  " << s->gem << ", " << s->weight_ct << " ct\n";
    }
    std::cout << '\n';
}

}  // namespace

int main(int argc, char** argv) {
    std::vector<std::string> args(argv + 1, argv + argc);
    bool color = POCKET_ISATTY(1) && std::getenv("NO_COLOR") == nullptr;
    std::string path, find;
    bool want_summary = false;

    for (std::size_t i = 0; i < args.size(); ++i) {
        if (args[i] == "--help" || args[i] == "-h") {
            std::cout << kUsage;
            return 0;
        } else if (args[i] == "--no-color") {
            color = false;
        } else if (args[i] == "--summary") {
            want_summary = true;
        } else if (args[i] == "--find" && i + 1 < args.size()) {
            find = args[++i];
        } else if (path.empty() && args[i].rfind("--", 0) != 0) {
            path = args[i];
        } else {
            std::cerr << "Unknown option '" << args[i] << "'.\n\n" << kUsage;
            return 64;
        }
    }
    if (path.empty()) {
        std::cerr << kUsage;
        return 64;
    }

    std::vector<pocket::Stone> stones;
    try {
        stones = pocket::load_export(path);
    } catch (const std::exception& e) {
        std::cerr << "Error: " << e.what() << ".\n";
        return 66;
    }
    const pocket::CodeIndex index(stones);

    if (want_summary) {
        std::cout << pocket::summary(stones, color);
        return 0;
    }
    if (!find.empty()) {
        const auto* stone = index.find(find);
        if (stone == nullptr) {
            std::cerr << "No stone with code " << find << ".\n";
            return 1;
        }
        std::cout << pocket::stone_card(*stone, color);
        return 0;
    }

    std::cout << "  " << index.size() << " stones loaded from " << path << ". Type a code, :s for a summary, :q to quit.\n\n";
    std::string typed;
    while (true) {
        std::cout << (color ? "\x1b[1;38;5;25mcode>\x1b[0m " : "code> ") << std::flush;
        if (!std::getline(std::cin, typed)) break;
        const auto trimmed = pocket::normalize_code(typed);
        if (trimmed.empty()) continue;
        if (trimmed == ":Q" || trimmed == "QUIT" || trimmed == "EXIT") break;
        if (trimmed == ":S") {
            std::cout << pocket::summary(stones, color) << '\n';
        } else if (trimmed == ":H" || trimmed == "?") {
            std::cout << kHelp << '\n';
        } else {
            show(index, typed, color);
        }
    }
    return 0;
}
