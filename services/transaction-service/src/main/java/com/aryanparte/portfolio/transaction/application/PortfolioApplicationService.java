package com.aryanparte.portfolio.transaction.application;

import com.aryanparte.portfolio.transaction.domain.Portfolio;
import com.aryanparte.portfolio.transaction.domain.PortfolioTransaction;
import com.aryanparte.portfolio.transaction.domain.Position;
import com.aryanparte.portfolio.transaction.domain.Security;
import com.aryanparte.portfolio.transaction.domain.TransactionEvent;
import com.aryanparte.portfolio.transaction.domain.TransactionSide;
import com.aryanparte.portfolio.transaction.domain.TransactionStatus;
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
public class PortfolioApplicationService {
    private static final int MONEY_SCALE = 4;
    private static final int POSITION_SCALE = 6;

    private final PortfolioStore store;
    private final TransactionEventPublisher eventPublisher;
    private final Clock clock;

    @Autowired
    public PortfolioApplicationService(PortfolioStore store, TransactionEventPublisher eventPublisher) {
        this(store, eventPublisher, Clock.systemUTC());
    }

    PortfolioApplicationService(PortfolioStore store, TransactionEventPublisher eventPublisher, Clock clock) {
        this.store = store;
        this.eventPublisher = eventPublisher;
        this.clock = clock;
    }

    @Transactional
    public Portfolio createPortfolio(String name, String ownerName, String currency, BigDecimal initialCash) {
        Instant now = clock.instant();
        BigDecimal cash = initialCash.setScale(MONEY_SCALE, RoundingMode.HALF_UP);
        return store.createPortfolio(new Portfolio(
                UUID.randomUUID(), name, ownerName, currency, cash, cash, 0, now, now
        ));
    }

    @Transactional
    public Security createSecurity(String symbol, String name, String sector, String currency) {
        return store.createSecurity(new Security(
                UUID.randomUUID(), symbol.toUpperCase(), name, sector, currency, clock.instant()
        ));
    }

    @Transactional(readOnly = true)
    public Portfolio getPortfolio(UUID id) {
        return store.findPortfolio(id, false)
                .orElseThrow(() -> new NotFoundException("Portfolio not found: " + id));
    }

    @Transactional(readOnly = true)
    public List<Position> getPositions(UUID portfolioId) {
        getPortfolio(portfolioId);
        return store.findPositions(portfolioId);
    }

    @Transactional(readOnly = true)
    public List<PortfolioTransaction> getTransactions(UUID portfolioId, int limit) {
        getPortfolio(portfolioId);
        return store.findTransactions(portfolioId, Math.min(Math.max(limit, 1), 500));
    }

    @Transactional
    public PortfolioTransaction submitTransaction(
            UUID portfolioId,
            UUID securityId,
            TransactionSide side,
            BigDecimal quantity,
            BigDecimal price,
            Instant occurredAt
    ) {
        Portfolio portfolio = store.findPortfolio(portfolioId, true)
                .orElseThrow(() -> new NotFoundException("Portfolio not found: " + portfolioId));
        store.findSecurity(securityId)
                .orElseThrow(() -> new NotFoundException("Security not found: " + securityId));

        BigDecimal normalizedQuantity = quantity.setScale(POSITION_SCALE, RoundingMode.HALF_UP);
        BigDecimal normalizedPrice = price.setScale(POSITION_SCALE, RoundingMode.HALF_UP);
        Position current = store.findPosition(portfolioId, securityId).orElseGet(() ->
                new Position(portfolioId, securityId, BigDecimal.ZERO.setScale(POSITION_SCALE),
                        BigDecimal.ZERO.setScale(POSITION_SCALE), BigDecimal.ZERO.setScale(POSITION_SCALE), clock.instant())
        );

        String rejection = rejectionReason(portfolio, current, side, normalizedQuantity, normalizedPrice);
        PortfolioTransaction transaction = rejection == null
                ? process(portfolio, current, side, normalizedQuantity, normalizedPrice, occurredAt)
                : rejected(portfolioId, securityId, side, normalizedQuantity, normalizedPrice, occurredAt, rejection);

        store.insertTransaction(transaction);
        eventPublisher.publish(TransactionEvent.from(transaction));
        return transaction;
    }

    private String rejectionReason(
            Portfolio portfolio, Position position, TransactionSide side, BigDecimal quantity, BigDecimal price
    ) {
        if (side == TransactionSide.BUY && portfolio.cashBalance().compareTo(quantity.multiply(price)) < 0) {
            return "INSUFFICIENT_CASH";
        }
        if (side == TransactionSide.SELL && position.quantity().compareTo(quantity) < 0) {
            return "INSUFFICIENT_POSITION";
        }
        return null;
    }

    private PortfolioTransaction process(
            Portfolio portfolio,
            Position current,
            TransactionSide side,
            BigDecimal quantity,
            BigDecimal price,
            Instant occurredAt
    ) {
        BigDecimal notional = quantity.multiply(price).setScale(MONEY_SCALE, RoundingMode.HALF_UP);
        BigDecimal newCash = side == TransactionSide.BUY
                ? portfolio.cashBalance().subtract(notional)
                : portfolio.cashBalance().add(notional);
        store.updatePortfolioCash(portfolio.id(), newCash, portfolio.version());

        Position updated = side == TransactionSide.BUY
                ? applyBuy(current, quantity, price)
                : applySell(current, quantity, price);
        store.upsertPosition(updated);

        Instant now = clock.instant();
        return new PortfolioTransaction(
                UUID.randomUUID(), portfolio.id(), current.securityId(), side, quantity, price,
                TransactionStatus.PROCESSED, null, occurredAt, now, now
        );
    }

    private Position applyBuy(Position current, BigDecimal quantity, BigDecimal price) {
        BigDecimal newQuantity = current.quantity().add(quantity);
        BigDecimal oldCost = current.quantity().multiply(current.averageCost());
        BigDecimal newCost = quantity.multiply(price);
        BigDecimal averageCost = oldCost.add(newCost).divide(newQuantity, POSITION_SCALE, RoundingMode.HALF_UP);
        return new Position(current.portfolioId(), current.securityId(), newQuantity, averageCost,
                current.realizedPnl(), clock.instant());
    }

    private Position applySell(Position current, BigDecimal quantity, BigDecimal price) {
        BigDecimal newQuantity = current.quantity().subtract(quantity);
        BigDecimal realized = current.realizedPnl()
                .add(price.subtract(current.averageCost()).multiply(quantity))
                .setScale(POSITION_SCALE, RoundingMode.HALF_UP);
        BigDecimal averageCost = newQuantity.signum() == 0
                ? BigDecimal.ZERO.setScale(POSITION_SCALE)
                : current.averageCost();
        return new Position(current.portfolioId(), current.securityId(), newQuantity, averageCost,
                realized, clock.instant());
    }

    private PortfolioTransaction rejected(
            UUID portfolioId, UUID securityId, TransactionSide side, BigDecimal quantity,
            BigDecimal price, Instant occurredAt, String reason
    ) {
        Instant now = clock.instant();
        return new PortfolioTransaction(
                UUID.randomUUID(), portfolioId, securityId, side, quantity, price,
                TransactionStatus.REJECTED, reason, occurredAt, now, now
        );
    }
}
