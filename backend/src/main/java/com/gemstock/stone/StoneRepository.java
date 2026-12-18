package com.gemstock.stone;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface StoneRepository extends JpaRepository<Stone, Long>, JpaSpecificationExecutor<Stone> {

    Optional<Stone> findByIdAndSellerId(Long id, Long sellerId);

    Optional<Stone> findBySellerIdAndCode(Long sellerId, String code);

    boolean existsBySellerIdAndCode(Long sellerId, String code);

    List<Stone> findAllBySellerId(Long sellerId);

    /** Finds a stone even if the seller typed the code without its dashes, slashes or dots. */
    @Query("""
            select s from Stone s
            where s.seller.id = :sellerId
              and replace(replace(replace(replace(s.code, '-', ''), '/', ''), '.', ''), '_', '') = :key
            """)
    List<Stone> findBySellerIdAndCodeKey(@Param("sellerId") Long sellerId, @Param("key") String key, Pageable page);

    @Query("""
            select s from Stone s
            where s.seller.id = :sellerId and s.code like concat(:prefix, '%')
            order by s.code
            """)
    List<Stone> findCodesStartingWith(@Param("sellerId") Long sellerId, @Param("prefix") String prefix, Pageable page);

    @Query("select s.code from Stone s where s.seller.id = :sellerId and s.code like concat(:prefix, '%')")
    List<String> findCodesWithPrefix(@Param("sellerId") Long sellerId, @Param("prefix") String prefix);
}
