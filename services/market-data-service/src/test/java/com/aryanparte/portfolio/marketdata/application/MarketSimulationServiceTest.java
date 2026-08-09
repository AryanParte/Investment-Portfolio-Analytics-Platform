package com.aryanparte.portfolio.marketdata.application;

import com.aryanparte.portfolio.marketdata.domain.MarketPrice;
import com.aryanparte.portfolio.marketdata.domain.MarketPriceEvent;
import com.aryanparte.portfolio.marketdata.domain.SecurityRef;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MarketSimulationServiceTest {
    private static final Instant NOW = Instant.parse("2025-09-01T14:30:00Z");
    private FakeStore store;
    private CapturingPublisher publisher;

    @BeforeEach
    void setUp() {
        store = new FakeStore();
        publisher = new CapturingPublisher();
        store.addSecurity("SYN001");
        store.addSecurity("SYN002");
        store.addSecurity("SYN003");
    }

    @Test
    void zeroDriftAndVolatilityKeepPriceStable() {
        MarketSimulationService simulator = simulator(3, 0.0, 0.0, 0.0);
        SecurityRef first = store.securities.values().iterator().next();
        store.prices.put(first.id(), new MarketPrice(
                first.id(), first.symbol(), bd("125.250000"), "USD", NOW.minusSeconds(60), "TEST"
        ));

        assertEquals(bd("125.250000"), simulator.nextPrice(bd("125.250000"), 1.5));
        assertEquals(3, simulator.generateBatch());
        assertEquals(bd("125.250000"), store.prices.get(first.id()).price());
    }

    @Test
    void batchPersistsAndPublishesContractCompatibleEvents() {
        MarketSimulationService simulator = simulator(2, 0.0001, 0.002, 0.25);

        assertEquals(2, simulator.generateBatch());
        assertEquals(2, store.inserted.size());
        assertEquals(2, publisher.events.size());
        MarketPriceEvent event = publisher.events.getFirst();
        assertEquals("MARKET_PRICE_UPDATED", event.eventType());
        assertEquals("SIMULATOR", event.price().source());
        assertEquals(NOW, event.price().observedAt());
        assertTrue(event.price().price().signum() > 0);
    }

    @Test
    void successiveBatchesPageAcrossAllSecuritiesAndWrap() {
        MarketSimulationService simulator = simulator(2, 0.0, 0.0, 0.0);

        assertEquals(2, simulator.generateBatch());
        assertEquals(1, simulator.generateBatch());
        assertEquals(2, simulator.generateBatch());
        assertEquals(5, store.inserted.size());
        assertEquals("SYN001", store.inserted.get(3).symbol());
        assertEquals("SYN002", store.inserted.get(4).symbol());
    }

    private MarketSimulationService simulator(int batchSize, double drift, double volatility, double shock) {
        return new MarketSimulationService(
                store, publisher, batchSize, drift, volatility,
                Clock.fixed(NOW, ZoneOffset.UTC), () -> shock
        );
    }

    private static BigDecimal bd(String value) {
        return new BigDecimal(value);
    }

    private static final class CapturingPublisher implements MarketPricePublisher {
        private final List<MarketPriceEvent> events = new ArrayList<>();

        @Override
        public void publish(MarketPriceEvent event) {
            events.add(event);
        }
    }

    private static final class FakeStore implements MarketDataStore {
        private final Map<UUID, SecurityRef> securities = new LinkedHashMap<>();
        private final Map<UUID, MarketPrice> prices = new LinkedHashMap<>();
        private final List<MarketPrice> inserted = new ArrayList<>();

        void addSecurity(String symbol) {
            UUID id = UUID.nameUUIDFromBytes(symbol.getBytes());
            securities.put(id, new SecurityRef(id, symbol, "USD"));
        }

        @Override
        public Optional<SecurityRef> findSecurity(UUID securityId) {
            return Optional.ofNullable(securities.get(securityId));
        }

        @Override
        public List<SecurityRef> findSecurities(int limit, int offset) {
            return securities.values().stream().skip(offset).limit(limit).toList();
        }

        @Override
        public Optional<MarketPrice> findLatest(UUID securityId) {
            return Optional.ofNullable(prices.get(securityId));
        }

        @Override
        public List<MarketPrice> findLatestPrices(int limit) {
            return prices.values().stream().limit(limit).toList();
        }

        @Override
        public List<MarketPrice> findHistory(UUID securityId, int limit) {
            return inserted.stream().filter(price -> price.securityId().equals(securityId)).limit(limit).toList();
        }

        @Override
        public void insert(MarketPrice price) {
            prices.put(price.securityId(), price);
            inserted.add(price);
        }
    }
}
