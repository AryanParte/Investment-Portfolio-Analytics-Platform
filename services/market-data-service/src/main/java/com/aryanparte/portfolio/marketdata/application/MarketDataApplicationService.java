package com.aryanparte.portfolio.marketdata.application;

import com.aryanparte.portfolio.marketdata.domain.MarketPrice;
import com.aryanparte.portfolio.marketdata.domain.MarketPriceEvent;
import com.aryanparte.portfolio.marketdata.domain.SecurityRef;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class MarketDataApplicationService {
    private static final int PRICE_SCALE = 6;

    private final MarketDataStore store;
    private final MarketPricePublisher publisher;
    private final Clock clock;

    @Autowired
    public MarketDataApplicationService(MarketDataStore store, MarketPricePublisher publisher) {
        this(store, publisher, Clock.systemUTC());
    }

    MarketDataApplicationService(MarketDataStore store, MarketPricePublisher publisher, Clock clock) {
        this.store = store;
        this.publisher = publisher;
        this.clock = clock;
    }

    @Transactional
    public MarketPrice recordPrice(UUID securityId, BigDecimal price, Instant observedAt, String source) {
        SecurityRef security = store.findSecurity(securityId)
                .orElseThrow(() -> new NotFoundException("Security not found: " + securityId));
        MarketPrice tick = new MarketPrice(
                security.id(), security.symbol(), price.setScale(PRICE_SCALE, RoundingMode.HALF_UP),
                security.currency(), observedAt == null ? clock.instant() : observedAt, source
        );
        store.insert(tick);
        publisher.publish(MarketPriceEvent.from(tick, clock.instant()));
        return tick;
    }

    @Transactional(readOnly = true)
    public MarketPrice latest(UUID securityId) {
        return store.findLatest(securityId)
                .orElseThrow(() -> new NotFoundException("No market price found for security: " + securityId));
    }

    @Transactional(readOnly = true)
    public List<MarketPrice> latestPrices(int limit) {
        return store.findLatestPrices(Math.min(Math.max(limit, 1), 1000));
    }

    @Transactional(readOnly = true)
    public List<MarketPrice> history(UUID securityId, int limit) {
        store.findSecurity(securityId)
                .orElseThrow(() -> new NotFoundException("Security not found: " + securityId));
        return store.findHistory(securityId, Math.min(Math.max(limit, 1), 5000));
    }
}
