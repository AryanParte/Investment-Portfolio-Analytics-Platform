package com.aryanparte.portfolio.transaction.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record TransactionEvent(
        UUID eventId,
        String eventType,
        Instant occurredAt,
        TransactionPayload transaction
) {
    public record TransactionPayload(
            UUID id,
            UUID portfolioId,
            UUID securityId,
            TransactionSide side,
            BigDecimal quantity,
            BigDecimal price,
            Instant occurredAt
    ) {
    }

    public static TransactionEvent from(PortfolioTransaction transaction) {
        return new TransactionEvent(
                UUID.randomUUID(),
                "TRANSACTION_" + transaction.status().name(),
                Instant.now(),
                new TransactionPayload(
                        transaction.id(), transaction.portfolioId(), transaction.securityId(),
                        transaction.side(), transaction.quantity(), transaction.price(), transaction.occurredAt()
                )
        );
    }
}

