// Tests for gemstock-pocket. A tiny harness keeps the build free of downloads.

#include <functional>
#include <iostream>
#include <stdexcept>
#include <string>
#include <vector>

#include "pocket/code_index.hpp"
#include "pocket/csv.hpp"
#include "pocket/format.hpp"
#include "pocket/stone.hpp"

namespace {

int failures = 0;
std::vector<std::pair<const char*, std::function<void()>>>& tests() {
    static std::vector<std::pair<const char*, std::function<void()>>> all;
    return all;
}
struct Register {
    Register(const char* name, std::function<void()> fn) { tests().emplace_back(name, std::move(fn)); }
};

#define TEST(name)                                     \
    void name();                                       \
    const Register register_##name(#name, name);       \
    void name()

#define CHECK(cond)                                                                          \
    do {                                                                                     \
        if (!(cond)) {                                                                       \
            ++failures;                                                                      \
            std::cerr << "  " << __FILE__ << ":" << __LINE__ << ": CHECK(" #cond ") failed\n"; \
        }                                                                                    \
    } while (0)

#define CHECK_EQ(a, b)                                                                              \
    do {                                                                                            \
        const auto va = (a);                                                                        \
        const auto vb = (b);                                                                        \
        if (!(va == vb)) {                                                                          \
            ++failures;                                                                             \
            std::cerr << "  " << __FILE__ << ":" << __LINE__ << ": " #a " == " #b "\n    got:      " \
                      << va << "\n    expected: " << vb << '\n';                                    \
        }                                                                                           \
    } while (0)

bool contains(const std::string& text, const std::string& part) { return text.find(part) != std::string::npos; }

const char* const kExport =
    "code,gem,color,weight_ct,pieces,shape,clarity,origin,treatment,dimensions,certified,cert_lab,cert_number,"
    "price,cost_price,currency,status,sold_price,location,notes\r\n"
    "BS-0001,Blue Sapphire,Royal Blue,3.12,1,Oval,EYE_CLEAN,LK,Unheated,,yes,GRS,GRS2025-1,18500,,USD,AVAILABLE,,Box A,"
    "\"Bright, no window\"\r\n"
    "BS-0002,Blue Sapphire,,2.05,1,,,LK,,,no,,,6400,,USD,PENDING,,,\r\n"
    "BS-0010,Blue Sapphire,,1,1,,,LK,,,no,,,900,,USD,AVAILABLE,,,\r\n"
    "RB/0001,Ruby,Pigeon Blood,1.21,1,,,MM,,,yes,,,24000,,USD,SOLD,22800,,\r\n"
    "MS-0001,Moonstone,,8.4,6,,INCLUDED,XX,,,no,,,950.5,,LKR,AVAILABLE,,,'=not a formula\r\n";

std::vector<pocket::Stone> stones() { return pocket::stones_from_export(pocket::parse_csv(kExport)); }

TEST(csv_reads_quotes_commas_and_line_breaks) {
    const auto rows = pocket::parse_csv("a,b\n\"x, y\",\"say \"\"hi\"\"\nthere\"\n\n");
    CHECK_EQ(rows.size(), std::size_t{2});
    CHECK_EQ(rows[1][0], std::string("x, y"));
    CHECK_EQ(rows[1][1], std::string("say \"hi\"\nthere"));
}

TEST(csv_skips_byte_order_mark_and_rejects_open_quote) {
    CHECK_EQ(pocket::parse_csv("\xEF\xBB\xBF" "code\nA")[0][0], std::string("code"));
    bool threw = false;
    try {
        pocket::parse_csv("code\n\"never closed");
    } catch (const std::runtime_error&) {
        threw = true;
    }
    CHECK(threw);
}

TEST(reads_the_gemstock_export) {
    const auto all = stones();
    CHECK_EQ(all.size(), std::size_t{5});
    CHECK_EQ(all[0].notes, std::string("Bright, no window"));
    CHECK(all[0].certified);
    CHECK_EQ(all[0].cert_lab, std::string("GRS"));
    CHECK_EQ(all[3].status, std::string("SOLD"));
    CHECK_EQ(all[4].pieces, 6);
    CHECK_EQ(all[4].currency, std::string("LKR"));
    CHECK_EQ(all[4].notes, std::string("=not a formula"));
}

TEST(explains_a_file_that_is_not_an_export) {
    std::string message;
    try {
        pocket::stones_from_export(pocket::parse_csv("Stone No,Wt\nA,1\n"));
    } catch (const std::runtime_error& e) {
        message = e.what();
    }
    CHECK(contains(message, "not a Gemstock export"));
}

TEST(codes_match_like_the_server) {
    CHECK_EQ(pocket::normalize_code(" bs 0001 "), std::string("BS0001"));
    CHECK_EQ(pocket::code_key("rb/0001"), std::string("RB0001"));

    const auto all = stones();
    const pocket::CodeIndex index(all);
    CHECK(index.find("BS-0001") == &all[0]);
    CHECK(index.find("bs-0001") == &all[0]);
    CHECK(index.find("bs 0001") == &all[0]);
    CHECK(index.find("BS0001") == &all[0]);
    CHECK(index.find("rb.0001") == &all[3]);
    CHECK(index.find("BS-000") == nullptr);
    CHECK(index.find("") == nullptr);
    CHECK(index.find("ZZ-1") == nullptr);
}

TEST(ambiguous_forgiving_match_finds_nothing) {
    auto all = stones();
    all.push_back(all[0]);
    all.back().code = "BS.0001";
    const pocket::CodeIndex index(all);
    CHECK(index.find("BS-0001") == &all[0]);  // exact still wins
    CHECK(index.find("BS0001") == nullptr);   // two stones share the key
}

TEST(prefix_lists_codes_in_order) {
    const auto all = stones();
    const pocket::CodeIndex index(all);
    const auto bs = index.starting_with("bs");
    CHECK_EQ(bs.size(), std::size_t{3});
    CHECK_EQ(bs[0]->code, std::string("BS-0001"));
    CHECK_EQ(bs[1]->code, std::string("BS-0002"));
    CHECK_EQ(bs[2]->code, std::string("BS-0010"));
    CHECK_EQ(index.starting_with("BS-001").size(), std::size_t{1});
    CHECK_EQ(index.starting_with("bs", 2).size(), std::size_t{2});
    CHECK(index.starting_with("Q").empty());
    CHECK_EQ(index.starting_with("").size(), std::size_t{5});
}

TEST(amounts_are_grouped_for_reading) {
    CHECK_EQ(pocket::group_amount("4500"), std::string("4,500"));
    CHECK_EQ(pocket::group_amount("1250000.00"), std::string("1,250,000"));
    CHECK_EQ(pocket::group_amount("480.5"), std::string("480.50"));
    CHECK_EQ(pocket::group_amount("999"), std::string("999"));
    CHECK_EQ(pocket::group_amount("-1200"), std::string("-1,200"));
    CHECK_EQ(pocket::money("18500", "USD"), std::string("$18,500"));
    CHECK_EQ(pocket::money("950.5", "LKR"), std::string("LKR 950.50"));
}

TEST(labels_and_countries) {
    CHECK_EQ(pocket::clarity_label("LOUPE_CLEAN"), std::string("Loupe clean"));
    CHECK_EQ(pocket::clarity_label("INCLUDED"), std::string("Not clean"));
    CHECK_EQ(pocket::country_name("LK"), std::string("Sri Lanka"));
    CHECK_EQ(pocket::country_name("MZ"), std::string("Mozambique"));
    CHECK_EQ(pocket::country_name("XX"), std::string("XX"));
}

TEST(card_shows_everything_a_customer_asks) {
    const auto card = pocket::stone_card(stones()[0], false);
    CHECK(contains(card, "BS-0001"));
    CHECK(contains(card, "Available"));
    CHECK(contains(card, "Blue Sapphire, Royal Blue"));
    CHECK(contains(card, "$18,500"));
    CHECK(contains(card, "$5,929 per ct"));
    CHECK(contains(card, "3.12 ct"));
    CHECK(contains(card, "Eye clean"));
    CHECK(contains(card, "Sri Lanka"));
    CHECK(contains(card, "GRS, No. GRS2025-1"));
    CHECK(!contains(card, "\x1b["));
    CHECK(contains(pocket::stone_card(stones()[0], true), "\x1b["));
    CHECK(contains(pocket::stone_card(stones()[4], false), "8.4 ct, 6 pcs"));
}

TEST(summary_counts_only_stones_in_hand) {
    const auto text = pocket::summary(stones(), false);
    CHECK(contains(text, "4 stones in hand (1 pending), 1 sold"));
    CHECK(contains(text, "14.57 ct in hand"));
    CHECK(contains(text, "$25,800"));
    CHECK(contains(text, "LKR 950.50"));
}

}  // namespace

int main() {
    for (const auto& [name, fn] : tests()) {
        const int before = failures;
        try {
            fn();
        } catch (const std::exception& e) {
            ++failures;
            std::cerr << "  threw: " << e.what() << '\n';
        }
        std::cout << (failures == before ? "PASS " : "FAIL ") << name << '\n';
    }
    std::cout << tests().size() << " tests, " << failures << " failed checks\n";
    return failures == 0 ? 0 : 1;
}
