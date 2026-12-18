package com.gemstock.stats;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import com.gemstock.auth.CurrentSeller;
import com.gemstock.stats.StatsDtos.StatsResponse;

@RestController
public class StatsController {

    private final StatsService statsService;

    public StatsController(StatsService statsService) {
        this.statsService = statsService;
    }

    @GetMapping("/api/stats")
    public StatsResponse stats(@AuthenticationPrincipal CurrentSeller seller) {
        return statsService.stats(seller);
    }
}
