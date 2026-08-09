package com.aryanparte.portfolio.marketdata.infrastructure;

import com.aryanparte.portfolio.marketdata.application.MarketDataStore;
import com.aryanparte.portfolio.marketdata.domain.MarketPrice;
import com.aryanparte.portfolio.marketdata.domain.SecurityRef;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public class JdbcMarketDataStore implements MarketDataStore {
    private final JdbcTemplate jdbc;

    public JdbcMarketDataStore(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<SecurityRef> findSecurity(UUID securityId) {
        return jdbc.query("""
                SELECT id, symbol, currency FROM securities WHERE id = ?
                """, this::security, securityId).stream().findFirst();
    }

    @Override
    public List<SecurityRef> findSecurities(int limit, int offset) {
        return jdbc.query("""
                SELECT id, symbol, currency FROM securities ORDER BY id LIMIT ? OFFSET ?
                """, this::security, limit, offset);
    }

    @Override
    public Optional<MarketPrice> findLatest(UUID securityId) {
        return jdbc.query("""
                SELECT mp.security_id, s.symbol, mp.price, s.currency, mp.observed_at, mp.source
                FROM market_prices mp JOIN securities s ON s.id = mp.security_id
                WHERE mp.security_id = ? ORDER BY mp.observed_at DESC LIMIT 1
                """, this::price, securityId).stream().findFirst();
    }

    @Override
    public List<MarketPrice> findLatestPrices(int limit) {
        return jdbc.query("""
                SELECT DISTINCT ON (mp.security_id)
                       mp.security_id, s.symbol, mp.price, s.currency, mp.observed_at, mp.source
                FROM market_prices mp JOIN securities s ON s.id = mp.security_id
                ORDER BY mp.security_id, mp.observed_at DESC
                LIMIT ?
                """, this::price, limit);
    }

    @Override
    public List<MarketPrice> findHistory(UUID securityId, int limit) {
        return jdbc.query("""
                SELECT mp.security_id, s.symbol, mp.price, s.currency, mp.observed_at, mp.source
                FROM market_prices mp JOIN securities s ON s.id = mp.security_id
                WHERE mp.security_id = ? ORDER BY mp.observed_at DESC LIMIT ?
                """, this::price, securityId, limit);
    }

    @Override
    public void insert(MarketPrice price) {
        jdbc.update("""
                INSERT INTO market_prices (security_id, price, observed_at, source)
                VALUES (?, ?, ?, ?)
                ON CONFLICT (security_id, observed_at) DO UPDATE SET
                    price = EXCLUDED.price,
                    source = EXCLUDED.source
                """, price.securityId(), price.price(), Timestamp.from(price.observedAt()), price.source());
    }

    private SecurityRef security(ResultSet rs, int row) throws SQLException {
        return new SecurityRef(
                rs.getObject("id", UUID.class), rs.getString("symbol"), rs.getString("currency")
        );
    }

    private MarketPrice price(ResultSet rs, int row) throws SQLException {
        return new MarketPrice(
                rs.getObject("security_id", UUID.class), rs.getString("symbol"), rs.getBigDecimal("price"),
                rs.getString("currency"), rs.getTimestamp("observed_at").toInstant(), rs.getString("source")
        );
    }
}

