package com.aryanparte.portfolio.transaction.application;

import com.aryanparte.portfolio.transaction.domain.Portfolio;
import com.aryanparte.portfolio.transaction.domain.PortfolioTransaction;
import com.aryanparte.portfolio.transaction.domain.Position;
import com.aryanparte.portfolio.transaction.domain.Security;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PortfolioStore {
    Portfolio createPortfolio(Portfolio portfolio);
    Security createSecurity(Security security);
    Optional<Portfolio> findPortfolio(UUID id, boolean forUpdate);
    Optional<Security> findSecurity(UUID id);
    Optional<Position> findPosition(UUID portfolioId, UUID securityId);
    void updatePortfolioCash(UUID portfolioId, BigDecimal cashBalance, long expectedVersion);
    void upsertPosition(Position position);
    void insertTransaction(PortfolioTransaction transaction);
    List<PortfolioTransaction> findTransactions(UUID portfolioId, int limit);
    List<Position> findPositions(UUID portfolioId);
}

