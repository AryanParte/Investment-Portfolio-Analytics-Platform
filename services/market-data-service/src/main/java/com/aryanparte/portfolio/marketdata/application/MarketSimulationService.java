package com.aryanparte.portfolio.marketdata.application;

import com.aryanparte.portfolio.marketdata.domain.MarketPrice;
import com.aryanparte.portfolio.marketdata.domain.MarketPriceEvent;
import com.aryanparte.portfolio.marketdata.domain.SecurityRef;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.DoubleSupplier;

@Service
@ConditionalOnProperty(name = "portfolio.simulator.enabled", havingValue = "true")
public class MarketSimulationService {
    private static final BigDecimal MINIMUM_PRICE = new BigDecimal("0.010000");

    private final MarketDataStore store;
    private final MarketPricePublisher publisher;
    private final int batchSize;
    private final double drift;
    private final double volatility;
    private final Clock clock;
    private final DoubleSupplier gaussian;
    private final AtomicInteger offset = new AtomicInteger();

    @Autowired
    public MarketSimulationService(
            MarketDataStore store,
            MarketPricePublisher publisher,
            @Value("${portfolio.simulator.batch-size}") int batchSize,
            @Value("${portfolio.simulator.drift}") double drift,
            @Value("${portfolio.simulator.volatility}") double volatility
    ) {
        this(store, publisher, batchSize, drift, volatility, Clock.systemUTC(),
                () -> ThreadLocalRandom.current().nextGaussian());
    }

    MarketSimulationService(
            MarketDataStore store,
            MarketPricePublisher publisher,
            int batchSize,
            double drift,
            double volatility,
            Clock clock,
            DoubleSupplier gaussian
    ) {
        if (batchSize < 1 || batchSize > 10_000) {
            throw new IllegalArgumentException("batchSize must be between 1 and 10000");
        }
        if (volatility < 0) {
            throw new IllegalArgumentException("volatility cannot be negative");
        }
        this.store = store;
        this.publisher = publisher;
        this.batchSize = batchSize;
        this.drift = drift;
        this.volatility = volatility;
        this.clock = clock;
        this.gaussian = gaussian;
    }

    @Scheduled(fixedDelayString = "${portfolio.simulator.interval-ms}")
    @Transactional
    public void scheduledBatch() {
        generateBatch();
    }

    public int generateBatch() {
        int pageOffset = offset.get();
        List<SecurityRef> securities = store.findSecurities(batchSize, pageOffset);
        if (securities.isEmpty() && pageOffset > 0) {
            offset.set(0);
            pageOffset = 0;
            securities = store.findSecurities(batchSize, 0);
        }

        Instant observedAt = clock.instant();
        for (SecurityRef security : securities) {
            BigDecimal previous = store.findLatest(security.id())
                    .map(MarketPrice::price)
                    .orElseGet(() -> initialPrice(security));
            BigDecimal next = nextPrice(previous, gaussian.getAsDouble());
            MarketPrice tick = new MarketPrice(
                    security.id(), security.symbol(), next, security.currency(), observedAt, "SIMULATOR"
            );
            store.insert(tick);
            publisher.publish(MarketPriceEvent.from(tick, observedAt));
        }
        offset.set(pageOffset + securities.size());
        return securities.size();
    }

    BigDecimal nextPrice(BigDecimal previous, double standardNormalShock) {
        double exponent = drift - (volatility * volatility / 2.0) + volatility * standardNormalShock;
        BigDecimal candidate = previous.multiply(BigDecimal.valueOf(Math.exp(exponent)));
        return candidate.max(MINIMUM_PRICE).setScale(6, RoundingMode.HALF_UP);
    }

    private BigDecimal initialPrice(SecurityRef security) {
        int wholeDollars = 50 + Math.floorMod(security.symbol().hashCode(), 451);
        return BigDecimal.valueOf(wholeDollars).setScale(6, RoundingMode.HALF_UP);
    }
}
