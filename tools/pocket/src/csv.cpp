#include "pocket/csv.hpp"

#include <stdexcept>

namespace pocket {

std::vector<Row> parse_csv(std::string_view text) {
    std::vector<Row> rows;
    Row row;
    std::string cell;
    bool quoted = false;
    bool cell_started = false;

    std::size_t i = 0;
    if (text.substr(0, 3) == "\xEF\xBB\xBF") {
        i = 3;  // UTF-8 byte order mark written by Excel
    }
    auto end_row = [&] {
        row.push_back(std::move(cell));
        cell.clear();
        cell_started = false;
        bool blank = true;
        for (const auto& c : row) {
            if (!c.empty()) {
                blank = false;
                break;
            }
        }
        if (!blank) {
            rows.push_back(std::move(row));
        }
        row.clear();
    };

    for (; i < text.size(); ++i) {
        const char c = text[i];
        if (quoted) {
            if (c == '"' && i + 1 < text.size() && text[i + 1] == '"') {
                cell += '"';
                ++i;
            } else if (c == '"') {
                quoted = false;
            } else {
                cell += c;
            }
        } else if (c == '"' && !cell_started) {
            quoted = true;
            cell_started = true;
        } else if (c == ',') {
            row.push_back(std::move(cell));
            cell.clear();
            cell_started = false;
        } else if (c == '\r' || c == '\n') {
            if (c == '\r' && i + 1 < text.size() && text[i + 1] == '\n') {
                ++i;
            }
            end_row();
        } else {
            cell += c;
            cell_started = true;
        }
    }
    if (quoted) {
        throw std::runtime_error("the file ends inside a quoted value");
    }
    if (cell_started || !row.empty()) {
        end_row();
    }
    return rows;
}

}  // namespace pocket
