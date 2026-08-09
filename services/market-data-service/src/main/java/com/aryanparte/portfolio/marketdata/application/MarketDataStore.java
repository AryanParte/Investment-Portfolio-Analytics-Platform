package com.aryanparte.portfolio.marketdata.application;

import com.aryanparte.portfolio.marketdata.domain.MarketPrice;
import com.aryanparte.portfolio.marketdata.domain.SecurityRef;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MarketDataStore {
    Optional<SecurityRef> findSecurity(UUID securityId);
    List<SecurityRef> findSecurities(int limit, int offset);
    Optional<MarketPrice> findLatest(UUID securityId);
    List<MarketPrice> findLatestPrices(int limit);
    List<MarketPrice> findHistory(UUID securityId, int limit);
    void insert(MarketPrice price);
}

