#pragma once

#include <cstddef>
#include <map>
#include <memory>
#include <string>
#include <string_view>
#include <vector>

#include "pocket/stone.hpp"

namespace pocket {

/// Upper case with whitespace removed: "bs 0001" -> "BS0001". Same rule as the server.
std::string normalize_code(std::string_view code);

/// normalize_code without separators too: "BS-0001", "bs.0001" and "BS0001" all give "BS0001".
std::string code_key(std::string_view code);

/// Finds stones by code as the seller types: exact matches first, then forgiving ones,
/// and every code that starts with what has been typed so far.
class CodeIndex {
public:
    explicit CodeIndex(const std::vector<Stone>& stones);

    /// The stone with this code, ignoring case, spaces and separators. Nullptr when there is
    /// no such stone, or when the forgiving match fits more than one stone.
    const Stone* find(std::string_view code) const;

    /// Stones whose code starts with the typed text (separators ignored), in code order.
    std::vector<const Stone*> starting_with(std::string_view prefix, std::size_t limit = 8) const;

    std::size_t size() const { return stones_.size(); }

private:
    struct Node {
        std::map<char, std::unique_ptr<Node>> children;
        std::vector<std::size_t> here;  // stones whose key ends at this node
    };

    void collect(const Node& node, std::vector<const Stone*>& out, std::size_t limit) const;

    const std::vector<Stone>& stones_;
    std::map<std::string, std::size_t> exact_;
    Node root_;
};

}  // namespace pocket
