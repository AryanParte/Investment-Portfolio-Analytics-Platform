package com.aryanparte.portfolio.transaction.domain;

import java.time.Instant;
import java.util.UUID;

public record Security(
        UUID id,
        String symbol,
        String name,
        String sector,
        String currency,
        Instant createdAt
) {
}

