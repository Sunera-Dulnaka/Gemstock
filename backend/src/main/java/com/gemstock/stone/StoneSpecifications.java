package com.gemstock.stone;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

import jakarta.persistence.criteria.Predicate;

final class StoneSpecifications {

    private StoneSpecifications() {
    }

    static Specification<Stone> matching(Long sellerId, StoneFilter f) {
        return (root, query, cb) -> {
            List<Predicate> where = new ArrayList<>();
            where.add(cb.equal(root.get("seller").get("id"), sellerId));

            if (f.q() != null && !f.q().isBlank()) {
                String like = "%" + f.q().trim().toLowerCase(Locale.ROOT) + "%";
                where.add(cb.or(
                        cb.like(cb.lower(root.get("code")), like),
                        cb.like(cb.lower(root.get("gemName")), like),
                        cb.like(cb.lower(cb.coalesce(root.get("color"), "")), like),
                        cb.like(cb.lower(cb.coalesce(root.get("shape"), "")), like),
                        cb.like(cb.lower(cb.coalesce(root.get("certNumber"), "")), like),
                        cb.like(cb.lower(cb.coalesce(root.get("certLab"), "")), like),
                        cb.like(cb.lower(cb.coalesce(root.get("location"), "")), like),
                        cb.like(cb.lower(cb.coalesce(root.get("notes"), "")), like)));
            }
            if (notEmpty(f.gemType())) {
                where.add(root.get("gemType").in(f.gemType()));
            }
            if (notEmpty(f.status())) {
                where.add(root.get("status").in(f.status()));
            }
            if (notEmpty(f.clarity())) {
                where.add(root.get("clarity").in(f.clarity()));
            }
            if (notEmpty(f.origin())) {
                where.add(root.get("origin").in(f.origin()));
            }
            if (f.certified() != null) {
                where.add(cb.equal(root.get("certified"), f.certified()));
            }
            if (f.minWeight() != null) {
                where.add(cb.greaterThanOrEqualTo(root.get("weightCt"), f.minWeight()));
            }
            if (f.maxWeight() != null) {
                where.add(cb.lessThanOrEqualTo(root.get("weightCt"), f.maxWeight()));
            }
            if (f.minPrice() != null) {
                where.add(cb.greaterThanOrEqualTo(root.get("price"), f.minPrice()));
            }
            if (f.maxPrice() != null) {
                where.add(cb.lessThanOrEqualTo(root.get("price"), f.maxPrice()));
            }
            return cb.and(where.toArray(Predicate[]::new));
        };
    }

    static Sort sort(String sort) {
        if (sort == null) {
            return Sort.by(Sort.Direction.DESC, "createdAt", "id");
        }
        return switch (sort) {
            case "oldest" -> Sort.by(Sort.Direction.ASC, "createdAt", "id");
            case "price_desc" -> Sort.by(Sort.Direction.DESC, "price").and(Sort.by("code"));
            case "price_asc" -> Sort.by(Sort.Direction.ASC, "price").and(Sort.by("code"));
            case "weight_desc" -> Sort.by(Sort.Direction.DESC, "weightCt").and(Sort.by("code"));
            case "weight_asc" -> Sort.by(Sort.Direction.ASC, "weightCt").and(Sort.by("code"));
            case "code" -> Sort.by("code");
            default -> Sort.by(Sort.Direction.DESC, "createdAt", "id");
        };
    }

    private static boolean notEmpty(List<?> list) {
        return list != null && !list.isEmpty();
    }
}
