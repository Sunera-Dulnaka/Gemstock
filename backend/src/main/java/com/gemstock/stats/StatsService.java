package com.gemstock.stats;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.gemstock.auth.AuthService;
import com.gemstock.auth.CurrentSeller;
import com.gemstock.catalog.Catalog.Gem;
import com.gemstock.catalog.CatalogService;
import com.gemstock.stats.StatsDtos.GemBreakdown;
import com.gemstock.stats.StatsDtos.MonthSales;
import com.gemstock.stats.StatsDtos.RecentSale;
import com.gemstock.stats.StatsDtos.StatsResponse;
import com.gemstock.stone.Stone;
import com.gemstock.stone.StoneRepository;
import com.gemstock.stone.StoneStatus;

@Service
public class StatsService {

    private static final int MONTHS = 6;

    private final StoneRepository stones;
    private final AuthService auth;
    private final CatalogService catalog;

    public StatsService(StoneRepository stones, AuthService auth, CatalogService catalog) {
        this.stones = stones;
        this.auth = auth;
        this.catalog = catalog;
    }

    @Transactional(readOnly = true)
    public StatsResponse stats(CurrentSeller current) {
        String currency = auth.load(current).getCurrency();
        List<Stone> all = stones.findAllBySellerId(current.id());

        long available = 0, pending = 0, sold = 0, certified = 0;
        BigDecimal carats = BigDecimal.ZERO, value = BigDecimal.ZERO, cost = BigDecimal.ZERO;
        BigDecimal revenue = BigDecimal.ZERO, profit = BigDecimal.ZERO;
        Map<String, GemAcc> byGem = new LinkedHashMap<>();
        Map<YearMonth, MonthAcc> months = new LinkedHashMap<>();
        YearMonth now = YearMonth.now(ZoneOffset.UTC);
        for (int i = MONTHS - 1; i >= 0; i--) {
            months.put(now.minusMonths(i), new MonthAcc());
        }

        for (Stone s : all) {
            if (s.isCertified()) {
                certified++;
            }
            GemAcc gem = byGem.computeIfAbsent(s.getGemType() + "|" + s.getGemName(),
                    k -> new GemAcc(s.getGemType(), s.getGemName()));
            if (s.getStatus() == StoneStatus.SOLD) {
                sold++;
                gem.sold++;
                BigDecimal soldFor = s.getSoldPrice() != null ? s.getSoldPrice() : s.getPrice();
                revenue = revenue.add(soldFor);
                if (s.getCostPrice() != null) {
                    profit = profit.add(soldFor.subtract(s.getCostPrice()));
                }
                if (s.getSoldAt() != null) {
                    MonthAcc m = months.get(YearMonth.from(s.getSoldAt().atZone(ZoneOffset.UTC)));
                    if (m != null) {
                        m.stones++;
                        m.revenue = m.revenue.add(soldFor);
                    }
                }
            } else {
                if (s.getStatus() == StoneStatus.PENDING) {
                    pending++;
                } else {
                    available++;
                }
                carats = carats.add(s.getWeightCt());
                value = value.add(s.getPrice());
                if (s.getCostPrice() != null) {
                    cost = cost.add(s.getCostPrice());
                }
                gem.inHand++;
                gem.carats = gem.carats.add(s.getWeightCt());
                gem.value = gem.value.add(s.getPrice());
            }
        }

        List<GemBreakdown> gems = byGem.values().stream()
                .sorted(Comparator.comparing((GemAcc g) -> g.value).reversed().thenComparing(g -> g.name))
                .map(g -> new GemBreakdown(g.type, g.name, catalog.gem(g.type).map(Gem::hex).orElse(null),
                        g.inHand, g.sold, g.carats, g.value))
                .toList();

        List<MonthSales> sales = new ArrayList<>();
        months.forEach((month, acc) -> sales.add(new MonthSales(month.toString(), acc.stones, acc.revenue)));

        List<RecentSale> recent = all.stream()
                .filter(s -> s.getStatus() == StoneStatus.SOLD && s.getSoldAt() != null)
                .sorted(Comparator.comparing(Stone::getSoldAt).reversed())
                .limit(5)
                .map(s -> new RecentSale(s.getId(), s.getCode(), s.getGemName(), s.getColor(), s.getWeightCt(),
                        s.getSoldPrice(), s.getSoldAt()))
                .toList();

        return new StatsResponse(currency, all.size(), available, pending, sold, certified, carats, value, cost,
                revenue, profit, gems, sales, recent);
    }

    private static final class GemAcc {
        final String type;
        final String name;
        long inHand;
        long sold;
        BigDecimal carats = BigDecimal.ZERO;
        BigDecimal value = BigDecimal.ZERO;

        GemAcc(String type, String name) {
            this.type = type;
            this.name = name;
        }
    }

    private static final class MonthAcc {
        long stones;
        BigDecimal revenue = BigDecimal.ZERO;
    }
}
