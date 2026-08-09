package com.aryanparte.portfolio.transaction.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record PortfolioTransaction(
        UUID id,
        UUID portfolioId,
        UUID securityId,
        TransactionSide side,
        BigDecimal quantity,
        BigDecimal price,
        TransactionStatus status,
        String rejectionReason,
        Instant occurredAt,
        Instant processedAt,
        Instant createdAt
) {
}

