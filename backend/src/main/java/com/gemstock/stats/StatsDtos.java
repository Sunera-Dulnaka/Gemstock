package com.gemstock.stats;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public final class StatsDtos {

    private StatsDtos() {
    }

    /**
     * The seller's account overview.
     *
     * @param inventoryValue sum of asking prices of stones still in hand (available + pending)
     * @param inventoryCost  sum of purchase costs of stones still in hand, where a cost was entered
     * @param soldRevenue    sum of sold prices
     * @param soldProfit     sold price minus cost, for sold stones that have a cost
     */
    public record StatsResponse(
            String currency,
            long totalStones,
            long available,
            long pending,
            long sold,
            long certified,
            BigDecimal caratsInHand,
            BigDecimal inventoryValue,
            BigDecimal inventoryCost,
            BigDecimal soldRevenue,
            BigDecimal soldProfit,
            List<GemBreakdown> byGem,
            List<MonthSales> salesByMonth,
            List<RecentSale> recentSales) {
    }

    public record GemBreakdown(String gemType, String gemName, String hex, long inHand, long sold,
                               BigDecimal carats, BigDecimal value) {
    }

    public record MonthSales(String month, long stones, BigDecimal revenue) {
    }

    public record RecentSale(Long id, String code, String gemName, String color, BigDecimal weightCt,
                             BigDecimal soldPrice, Instant soldAt) {
    }
}
