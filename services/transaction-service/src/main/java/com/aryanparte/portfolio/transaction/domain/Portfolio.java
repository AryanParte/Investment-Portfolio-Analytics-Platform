package com.aryanparte.portfolio.transaction.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record Portfolio(
        UUID id,
        String name,
        String ownerName,
        String baseCurrency,
        BigDecimal initialCash,
        BigDecimal cashBalance,
        long version,
        Instant createdAt,
        Instant updatedAt
) {
}

