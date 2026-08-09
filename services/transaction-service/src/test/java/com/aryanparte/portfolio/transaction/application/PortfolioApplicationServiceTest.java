package com.aryanparte.portfolio.transaction.application;

import com.aryanparte.portfolio.transaction.domain.Portfolio;
import com.aryanparte.portfolio.transaction.domain.PortfolioTransaction;
import com.aryanparte.portfolio.transaction.domain.Position;
import com.aryanparte.portfolio.transaction.domain.Security;
import com.aryanparte.portfolio.transaction.domain.TransactionEvent;
import com.aryanparte.portfolio.transaction.domain.TransactionSide;
import com.aryanparte.portfolio.transaction.domain.TransactionStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class PortfolioApplicationServiceTest {
    private static final Instant NOW = Instant.parse("2025-08-15T12:00:00Z");
    private static final UUID PORTFOLIO_ID = UUID.fromString("10000000-0000-0000-0000-000000000001");
    private static final UUID SECURITY_ID = UUID.fromString("20000000-0000-0000-0000-000000000001");

    private FakeStore store;
    private CapturingPublisher publisher;
    private PortfolioApplicationService service;

    @BeforeEach
    void setUp() {
        store = new FakeStore();
        publisher = new CapturingPublisher();
        service = new PortfolioApplicationService(store, publisher, Clock.fixed(NOW, ZoneOffset.UTC));
        store.portfolios.put(PORTFOLIO_ID, new Portfolio(
                PORTFOLIO_ID, "Growth", "Aryan", "USD", bd("10000.0000"), bd("10000.0000"), 0, NOW, NOW
        ));
        store.securities.put(SECURITY_ID, new Security(
                SECURITY_ID, "ACME", "Acme Corp", "Technology", "USD", NOW
        ));
    }

    @Test
    void buyUpdatesCashAndWeightedAveragePosition() {
        PortfolioTransaction transaction = service.submitTransaction(
                PORTFOLIO_ID, SECURITY_ID, TransactionSide.BUY, bd("10"), bd("125"), NOW
        );

        assertEquals(TransactionStatus.PROCESSED, transaction.status());
        assertEquals(bd("8750.0000"), store.portfolios.get(PORTFOLIO_ID).cashBalance());
        Position position = store.positions.get(new PositionKey(PORTFOLIO_ID, SECURITY_ID));
        assertEquals(bd("10.000000"), position.quantity());
        assertEquals(bd("125.000000"), position.averageCost());
        assertEquals("TRANSACTION_PROCESSED", publisher.events.getFirst().eventType());
    }

    @Test
    void buyIsRejectedWithoutMutatingCashWhenFundsAreInsufficient() {
        PortfolioTransaction transaction = service.submitTransaction(
                PORTFOLIO_ID, SECURITY_ID, TransactionSide.BUY, bd("100"), bd("125"), NOW
        );

        assertEquals(TransactionStatus.REJECTED, transaction.status());
        assertEquals("INSUFFICIENT_CASH", transaction.rejectionReason());
        assertEquals(bd("10000.0000"), store.portfolios.get(PORTFOLIO_ID).cashBalance());
        assertNull(store.positions.get(new PositionKey(PORTFOLIO_ID, SECURITY_ID)));
        assertEquals("TRANSACTION_REJECTED", publisher.events.getFirst().eventType());
    }

    @Test
    void sellRealizesProfitAndReturnsCash() {
        service.submitTransaction(PORTFOLIO_ID, SECURITY_ID, TransactionSide.BUY, bd("10"), bd("100"), NOW);
        PortfolioTransaction sell = service.submitTransaction(
                PORTFOLIO_ID, SECURITY_ID, TransactionSide.SELL, bd("4"), bd("125"), NOW
        );

        assertEquals(TransactionStatus.PROCESSED, sell.status());
        assertEquals(bd("9500.0000"), store.portfolios.get(PORTFOLIO_ID).cashBalance());
        Position position = store.positions.get(new PositionKey(PORTFOLIO_ID, SECURITY_ID));
        assertEquals(bd("6.000000"), position.quantity());
        assertEquals(bd("100.000000"), position.averageCost());
        assertEquals(bd("100.000000"), position.realizedPnl());
    }

    private static BigDecimal bd(String value) {
        return new BigDecimal(value);
    }

    private record PositionKey(UUID portfolioId, UUID securityId) {
    }

    private static final class CapturingPublisher implements TransactionEventPublisher {
        private final List<TransactionEvent> events = new ArrayList<>();

        @Override
        public void publish(TransactionEvent event) {
            events.add(event);
        }
    }

    private static final class FakeStore implements PortfolioStore {
        private final Map<UUID, Portfolio> portfolios = new HashMap<>();
        private final Map<UUID, Security> securities = new HashMap<>();
        private final Map<PositionKey, Position> positions = new HashMap<>();
        private final List<PortfolioTransaction> transactions = new ArrayList<>();

        @Override
        public Portfolio createPortfolio(Portfolio portfolio) {
            portfolios.put(portfolio.id(), portfolio);
            return portfolio;
        }

        @Override
        public Security createSecurity(Security security) {
            securities.put(security.id(), security);
            return security;
        }

        @Override
        public Optional<Portfolio> findPortfolio(UUID id, boolean forUpdate) {
            return Optional.ofNullable(portfolios.get(id));
        }

        @Override
        public Optional<Security> findSecurity(UUID id) {
            return Optional.ofNullable(securities.get(id));
        }

        @Override
        public Optional<Position> findPosition(UUID portfolioId, UUID securityId) {
            return Optional.ofNullable(positions.get(new PositionKey(portfolioId, securityId)));
        }

        @Override
        public void updatePortfolioCash(UUID id, BigDecimal cash, long expectedVersion) {
            Portfolio old = portfolios.get(id);
            if (old.version() != expectedVersion) {
                throw new ConcurrentUpdateException("Version mismatch");
            }
            portfolios.put(id, new Portfolio(
                    old.id(), old.name(), old.ownerName(), old.baseCurrency(), old.initialCash(), cash,
                    old.version() + 1, old.createdAt(), NOW
            ));
        }

        @Override
        public void upsertPosition(Position position) {
            positions.put(new PositionKey(position.portfolioId(), position.securityId()), position);
        }

        @Override
        public void insertTransaction(PortfolioTransaction transaction) {
            transactions.add(transaction);
        }

        @Override
        public List<PortfolioTransaction> findTransactions(UUID portfolioId, int limit) {
            return transactions.stream().filter(t -> t.portfolioId().equals(portfolioId)).limit(limit).toList();
        }

        @Override
        public List<Position> findPositions(UUID portfolioId) {
            return positions.values().stream().filter(p -> p.portfolioId().equals(portfolioId)).toList();
        }
    }
}

