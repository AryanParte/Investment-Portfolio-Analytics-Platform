package com.aryanparte.portfolio.transaction.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record Position(
        UUID portfolioId,
        UUID securityId,
        BigDecimal quantity,
        BigDecimal averageCost,
        BigDecimal realizedPnl,
        Instant updatedAt
) {
}

