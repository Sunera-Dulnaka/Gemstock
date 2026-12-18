#include "pocket/format.hpp"

#include <cmath>
#include <cstdio>
#include <map>
#include <sstream>
#include <string>
#include <utility>

namespace pocket {
namespace {

const std::map<std::string, std::string, std::less<>>& countries() {
    static const std::map<std::string, std::string, std::less<>> table = {
#include "countries.inc"
    };
    return table;
}

const char* const kReset = "\x1b[0m";
const char* const kBold = "\x1b[1m";
const char* const kDim = "\x1b[2m";
const char* const kPrice = "\x1b[1;38;5;94;48;5;230m";  // brass on cream, like the app's price band
const char* const kBlue = "\x1b[1;38;5;25m";

std::string paint(const std::string& text, const char* style, bool color) {
    return color ? std::string(style) + text + kReset : text;
}

double to_number(std::string_view text) {
    try {
        return std::stod(std::string(text));
    } catch (const std::exception&) {
        return 0;
    }
}

std::string fixed2(double value) {
    char buffer[64];
    std::snprintf(buffer, sizeof buffer, "%.2f", value);
    return buffer;
}

std::string status_label(const std::string& status, bool color) {
    if (status == "SOLD") return paint("Sold", "\x1b[1;38;5;245m", color);
    if (status == "PENDING") return paint("Pending", "\x1b[1;38;5;172m", color);
    return paint("Available", "\x1b[1;38;5;28m", color);
}

void line(std::ostringstream& out, const char* label, const std::string& value, bool color) {
    if (value.empty()) return;
    std::string padded = label;
    padded.resize(13, ' ');
    out << "  " << paint(padded, kDim, color) << value << '\n';
}

}  // namespace

std::string group_amount(std::string_view amount) {
    std::string text(amount);
    bool negative = !text.empty() && text[0] == '-';
    if (negative) text.erase(0, 1);
    std::string whole = text;
    std::string fraction;
    if (const auto dot = text.find('.'); dot != std::string::npos) {
        whole = text.substr(0, dot);
        fraction = text.substr(dot + 1);
    }
    if (whole.empty()) whole = "0";
    // Keep cents only when there are some: 4500.00 -> 4,500 but 480.5 -> 480.50.
    if (fraction.find_first_not_of('0') == std::string::npos) {
        fraction.clear();
    } else {
        fraction.resize(std::max<std::size_t>(2, fraction.size()), '0');
    }
    std::string grouped;
    for (std::size_t i = 0; i < whole.size(); ++i) {
        if (i > 0 && (whole.size() - i) % 3 == 0) grouped += ',';
        grouped += whole[i];
    }
    return (negative ? "-" : "") + grouped + (fraction.empty() ? "" : "." + fraction);
}

std::string money(std::string_view amount, std::string_view currency) {
    const std::string grouped = group_amount(amount);
    if (currency == "USD") return "$" + grouped;
    return std::string(currency) + " " + grouped;
}

std::string clarity_label(std::string_view clarity) {
    if (clarity == "LOUPE_CLEAN") return "Loupe clean";
    if (clarity == "EYE_CLEAN") return "Eye clean";
    if (clarity == "INCLUDED") return "Not clean";
    return std::string(clarity);
}

std::string country_name(std::string_view code) {
    const auto& table = countries();
    const auto it = table.find(code);
    return it == table.end() ? std::string(code) : it->second;
}

std::string stone_card(const Stone& s, bool color) {
    std::ostringstream out;
    out << '\n' << "  " << paint(s.code, kBlue, color) << "   " << status_label(s.status, color) << '\n';
    out << "  " << paint(s.gem, kBold, color) << (s.color.empty() ? "" : ", " + s.color) << "\n\n";

    std::string price = "  " + money(s.price, s.currency) + "  ";
    const double weight = to_number(s.weight_ct);
    std::string per_ct;
    if (weight > 0) {
        const double each = std::round(to_number(s.price) / weight);
        per_ct = money(fixed2(each), s.currency) + " per ct";
    }
    out << "  " << paint(price, kPrice, color) << (per_ct.empty() ? "" : "   " + paint(per_ct, kDim, color))
        << "\n\n";

    line(out, "Weight", s.weight_ct + " ct" + (s.pieces > 1 ? ", " + std::to_string(s.pieces) + " pcs" : ""), color);
    line(out, "Shape", s.shape, color);
    line(out, "Clarity", clarity_label(s.clarity), color);
    line(out, "Origin", s.origin.empty() ? "" : country_name(s.origin), color);
    line(out, "Treatment", s.treatment, color);
    line(out, "Size", s.dimensions, color);
    std::string certificate = "No";
    if (s.certified) {
        certificate = s.cert_lab.empty() ? "Yes" : s.cert_lab;
        if (!s.cert_number.empty()) certificate += ", No. " + s.cert_number;
    }
    line(out, "Certificate", certificate, color);
    line(out, "Kept in", s.location, color);
    line(out, "Notes", s.notes, color);
    return out.str();
}

std::string summary(const std::vector<Stone>& stones, bool color) {
    std::size_t in_hand = 0, pending = 0, sold = 0;
    double carats = 0;
    std::map<std::string, double> value;
    for (const auto& s : stones) {
        if (s.status == "SOLD") {
            ++sold;
            continue;
        }
        ++in_hand;
        if (s.status == "PENDING") ++pending;
        carats += to_number(s.weight_ct);
        value[s.currency] += to_number(s.price);
    }
    std::ostringstream out;
    out << "  " << paint(std::to_string(in_hand) + " stones in hand", kBold, color) << " (" << pending
        << " pending), " << sold << " sold\n";
    out << "  " << group_amount(fixed2(carats)) << " ct in hand\n";
    for (const auto& [currency, total] : value) {
        out << "  " << paint(" " + money(fixed2(total), currency) + " ", kPrice, color) << " asking value\n";
    }
    return out.str();
}

}  // namespace pocket
