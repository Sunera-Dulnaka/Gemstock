#pragma once

#include <string>
#include <string_view>
#include <vector>

namespace pocket {

using Row = std::vector<std::string>;

/// Splits CSV text into rows (RFC 4180: quoted commas, doubled quotes, line breaks inside quotes).
/// Throws std::runtime_error if the text ends inside a quoted value.
std::vector<Row> parse_csv(std::string_view text);

}  // namespace pocket
