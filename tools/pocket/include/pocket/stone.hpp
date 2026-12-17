#pragma once

#include <string>
#include <vector>

#include "pocket/csv.hpp"

namespace pocket {

/// One stone from the Gemstock CSV export. Numbers stay as written so they print exactly.
struct Stone {
    std::string code;
    std::string gem;
    std::string color;
    std::string weight_ct;
    int pieces = 1;
    std::string shape;
    std::string clarity;     // LOUPE_CLEAN, EYE_CLEAN, INCLUDED or empty
    std::string origin;      // ISO country code
    std::string treatment;
    std::string dimensions;
    bool certified = false;
    std::string cert_lab;
    std::string cert_number;
    std::string price;
    std::string currency = "USD";
    std::string status = "AVAILABLE";  // AVAILABLE, PENDING or SOLD
    std::string location;
    std::string notes;
};

/// Reads the stones from the rows of a Gemstock export. The first row must be its header.
/// Throws std::runtime_error naming the problem when a required column is missing.
std::vector<Stone> stones_from_export(const std::vector<Row>& rows);

/// Loads and parses an export file.
std::vector<Stone> load_export(const std::string& path);

}  // namespace pocket
