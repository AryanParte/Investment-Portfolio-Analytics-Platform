package com.aryanparte.portfolio.marketdata.domain;

import java.time.Instant;
import java.util.UUID;

public record MarketPriceEvent(
        UUID eventId,
        String eventType,
        Instant occurredAt,
        MarketPrice price
) {
    public static MarketPriceEvent from(MarketPrice price, Instant occurredAt) {
        return new MarketPriceEvent(UUID.randomUUID(), "MARKET_PRICE_UPDATED", occurredAt, price);
    }
}

