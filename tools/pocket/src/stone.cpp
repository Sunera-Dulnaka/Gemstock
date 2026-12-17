#include "pocket/stone.hpp"

#include <algorithm>
#include <cctype>
#include <fstream>
#include <map>
#include <sstream>
#include <stdexcept>

namespace pocket {
namespace {

std::string lower_trim(std::string s) {
    auto not_space = [](unsigned char c) { return !std::isspace(c); };
    s.erase(s.begin(), std::find_if(s.begin(), s.end(), not_space));
    s.erase(std::find_if(s.rbegin(), s.rend(), not_space).base(), s.end());
    std::transform(s.begin(), s.end(), s.begin(), [](unsigned char c) { return static_cast<char>(std::tolower(c)); });
    return s;
}

/// The export guards text starting with = + - @ with an apostrophe; show the original.
std::string unguard(const std::string& value) {
    if (value.size() > 1 && value[0] == '\'' && std::string("=+-@").find(value[1]) != std::string::npos) {
        return value.substr(1);
    }
    return value;
}

}  // namespace

std::vector<Stone> stones_from_export(const std::vector<Row>& rows) {
    if (rows.empty()) {
        throw std::runtime_error("the file is empty");
    }
    std::map<std::string, std::size_t> column;
    for (std::size_t i = 0; i < rows[0].size(); ++i) {
        column.emplace(lower_trim(rows[0][i]), i);
    }
    for (const char* required : {"code", "gem", "weight_ct", "price"}) {
        if (column.find(required) == column.end()) {
            throw std::runtime_error(std::string("this is not a Gemstock export: it has no '") + required +
                                     "' column. Export it from Inventory > Export CSV in the app");
        }
    }

    std::vector<Stone> stones;
    for (std::size_t r = 1; r < rows.size(); ++r) {
        const Row& row = rows[r];
        auto get = [&](const char* name) -> std::string {
            auto it = column.find(name);
            return it != column.end() && it->second < row.size() ? unguard(row[it->second]) : std::string();
        };
        Stone s;
        s.code = get("code");
        if (s.code.empty()) {
            continue;
        }
        s.gem = get("gem");
        s.color = get("color");
        s.weight_ct = get("weight_ct");
        try {
            const int pieces = std::stoi(get("pieces"));
            s.pieces = pieces > 0 ? pieces : 1;
        } catch (const std::exception&) {
            s.pieces = 1;
        }
        s.shape = get("shape");
        s.clarity = get("clarity");
        s.origin = get("origin");
        s.treatment = get("treatment");
        s.dimensions = get("dimensions");
        s.certified = lower_trim(get("certified")) == "yes";
        s.cert_lab = get("cert_lab");
        s.cert_number = get("cert_number");
        s.price = get("price");
        if (const auto currency = get("currency"); !currency.empty()) {
            s.currency = currency;
        }
        if (const auto status = get("status"); !status.empty()) {
            s.status = status;
        }
        s.location = get("location");
        s.notes = get("notes");
        stones.push_back(std::move(s));
    }
    return stones;
}

std::vector<Stone> load_export(const std::string& path) {
    std::ifstream in(path, std::ios::binary);
    if (!in) {
        throw std::runtime_error("cannot open '" + path + "'");
    }
    std::ostringstream text;
    text << in.rdbuf();
    return stones_from_export(parse_csv(text.str()));
}

}  // namespace pocket
