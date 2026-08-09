package com.aryanparte.portfolio.marketdata.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record MarketPrice(
        UUID securityId,
        String symbol,
        BigDecimal price,
        String currency,
        Instant observedAt,
        String source
) {
}

