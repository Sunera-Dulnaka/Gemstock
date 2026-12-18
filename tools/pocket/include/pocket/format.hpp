#pragma once

#include <string>
#include <string_view>
#include <vector>

#include "pocket/stone.hpp"

namespace pocket {

/// "4500" -> "4,500"; "480.5" -> "480.50"; "1250000.00" -> "1,250,000".
std::string group_amount(std::string_view amount);

/// "$4,500" for US dollars, otherwise "LKR 1,250,000".
std::string money(std::string_view amount, std::string_view currency);

/// "Loupe clean", "Eye clean", "Not clean".
std::string clarity_label(std::string_view clarity);

/// "Sri Lanka" for "LK"; the code itself when unknown.
std::string country_name(std::string_view code);

/// The stone as a card for the terminal. With color, the price is highlighted.
std::string stone_card(const Stone& stone, bool color);

/// Totals for the stones still in hand: count, carats and asking value per currency.
std::string summary(const std::vector<Stone>& stones, bool color);

}  // namespace pocket
