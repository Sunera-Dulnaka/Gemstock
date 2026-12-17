#include "pocket/code_index.hpp"

#include <algorithm>
#include <cctype>

namespace pocket {

std::string normalize_code(std::string_view code) {
    std::string out;
    out.reserve(code.size());
    for (const char ch : code) {
        const auto c = static_cast<unsigned char>(ch);
        if (!std::isspace(c)) {
            out += static_cast<char>(std::toupper(c));
        }
    }
    return out;
}

std::string code_key(std::string_view code) {
    std::string out = normalize_code(code);
    out.erase(std::remove_if(out.begin(), out.end(), [](char c) { return c == '-' || c == '/' || c == '.' || c == '_'; }),
              out.end());
    return out;
}

CodeIndex::CodeIndex(const std::vector<Stone>& stones) : stones_(stones) {
    for (std::size_t i = 0; i < stones.size(); ++i) {
        exact_.emplace(normalize_code(stones[i].code), i);
        Node* node = &root_;
        for (const char c : code_key(stones[i].code)) {
            auto& child = node->children[c];
            if (!child) {
                child = std::make_unique<Node>();
            }
            node = child.get();
        }
        node->here.push_back(i);
    }
}

const Stone* CodeIndex::find(std::string_view code) const {
    if (auto it = exact_.find(normalize_code(code)); it != exact_.end()) {
        return &stones_[it->second];
    }
    const Node* node = &root_;
    for (const char c : code_key(code)) {
        auto it = node->children.find(c);
        if (it == node->children.end()) {
            return nullptr;
        }
        node = it->second.get();
    }
    // "BS0001" for "BS-0001" is fine; two stones that differ only in separators are ambiguous.
    return node != &root_ && node->here.size() == 1 ? &stones_[node->here.front()] : nullptr;
}

std::vector<const Stone*> CodeIndex::starting_with(std::string_view prefix, std::size_t limit) const {
    std::vector<const Stone*> out;
    const Node* node = &root_;
    for (const char c : code_key(prefix)) {
        auto it = node->children.find(c);
        if (it == node->children.end()) {
            return out;
        }
        node = it->second.get();
    }
    collect(*node, out, limit);
    return out;
}

void CodeIndex::collect(const Node& node, std::vector<const Stone*>& out, std::size_t limit) const {
    for (const std::size_t i : node.here) {
        if (out.size() >= limit) {
            return;
        }
        out.push_back(&stones_[i]);
    }
    for (const auto& [c, child] : node.children) {  // std::map keeps codes in order
        if (out.size() >= limit) {
            return;
        }
        collect(*child, out, limit);
    }
}

}  // namespace pocket
