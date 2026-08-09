package com.aryanparte.portfolio.transaction.infrastructure;

import com.aryanparte.portfolio.transaction.application.ConcurrentUpdateException;
import com.aryanparte.portfolio.transaction.application.PortfolioStore;
import com.aryanparte.portfolio.transaction.domain.Portfolio;
import com.aryanparte.portfolio.transaction.domain.PortfolioTransaction;
import com.aryanparte.portfolio.transaction.domain.Position;
import com.aryanparte.portfolio.transaction.domain.Security;
import com.aryanparte.portfolio.transaction.domain.TransactionSide;
import com.aryanparte.portfolio.transaction.domain.TransactionStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public class JdbcPortfolioStore implements PortfolioStore {
    private final JdbcTemplate jdbc;

    public JdbcPortfolioStore(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Portfolio createPortfolio(Portfolio p) {
        jdbc.update("""
                INSERT INTO portfolios
                    (id, name, owner_name, base_currency, initial_cash, cash_balance, version, created_at, updated_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                """, p.id(), p.name(), p.ownerName(), p.baseCurrency(), p.initialCash(), p.cashBalance(),
                p.version(), Timestamp.from(p.createdAt()), Timestamp.from(p.updatedAt()));
        return p;
    }

    @Override
    public Security createSecurity(Security s) {
        jdbc.update("""
                INSERT INTO securities (id, symbol, name, sector, currency, created_at)
                VALUES (?, ?, ?, ?, ?, ?)
                """, s.id(), s.symbol(), s.name(), s.sector(), s.currency(), Timestamp.from(s.createdAt()));
        return s;
    }

    @Override
    public Optional<Portfolio> findPortfolio(UUID id, boolean forUpdate) {
        String sql = """
                SELECT id, name, owner_name, base_currency, initial_cash, cash_balance, version, created_at, updated_at
                FROM portfolios WHERE id = ?
                """ + (forUpdate ? " FOR UPDATE" : "");
        return jdbc.query(sql, this::portfolio, id).stream().findFirst();
    }

    @Override
    public Optional<Security> findSecurity(UUID id) {
        return jdbc.query("""
                SELECT id, symbol, name, sector, currency, created_at FROM securities WHERE id = ?
                """, this::security, id).stream().findFirst();
    }

    @Override
    public Optional<Position> findPosition(UUID portfolioId, UUID securityId) {
        return jdbc.query("""
                SELECT portfolio_id, security_id, quantity, average_cost, realized_pnl, updated_at
                FROM positions WHERE portfolio_id = ? AND security_id = ?
                """, this::position, portfolioId, securityId).stream().findFirst();
    }

    @Override
    public void updatePortfolioCash(UUID portfolioId, BigDecimal cashBalance, long expectedVersion) {
        int updated = jdbc.update("""
                UPDATE portfolios SET cash_balance = ?, version = version + 1, updated_at = NOW()
                WHERE id = ? AND version = ?
                """, cashBalance, portfolioId, expectedVersion);
        if (updated != 1) {
            throw new ConcurrentUpdateException("Portfolio was concurrently modified: " + portfolioId);
        }
    }

    @Override
    public void upsertPosition(Position p) {
        jdbc.update("""
                INSERT INTO positions
                    (portfolio_id, security_id, quantity, average_cost, realized_pnl, updated_at)
                VALUES (?, ?, ?, ?, ?, ?)
                ON CONFLICT (portfolio_id, security_id) DO UPDATE SET
                    quantity = EXCLUDED.quantity,
                    average_cost = EXCLUDED.average_cost,
                    realized_pnl = EXCLUDED.realized_pnl,
                    updated_at = EXCLUDED.updated_at
                """, p.portfolioId(), p.securityId(), p.quantity(), p.averageCost(), p.realizedPnl(),
                Timestamp.from(p.updatedAt()));
    }

    @Override
    public void insertTransaction(PortfolioTransaction t) {
        jdbc.update("""
                INSERT INTO transactions
                    (id, portfolio_id, security_id, side, quantity, price, status, rejection_reason,
                     occurred_at, processed_at, created_at)
                VALUES (?, ?, ?, CAST(? AS transaction_side), ?, ?, CAST(? AS transaction_status), ?, ?, ?, ?)
                """, t.id(), t.portfolioId(), t.securityId(), t.side().name(), t.quantity(), t.price(),
                t.status().name(), t.rejectionReason(), Timestamp.from(t.occurredAt()),
                Timestamp.from(t.processedAt()), Timestamp.from(t.createdAt()));
    }

    @Override
    public List<PortfolioTransaction> findTransactions(UUID portfolioId, int limit) {
        return jdbc.query("""
                SELECT id, portfolio_id, security_id, side, quantity, price, status, rejection_reason,
                       occurred_at, processed_at, created_at
                FROM transactions WHERE portfolio_id = ? ORDER BY occurred_at DESC LIMIT ?
                """, this::transaction, portfolioId, limit);
    }

    @Override
    public List<Position> findPositions(UUID portfolioId) {
        return jdbc.query("""
                SELECT portfolio_id, security_id, quantity, average_cost, realized_pnl, updated_at
                FROM positions WHERE portfolio_id = ? ORDER BY security_id
                """, this::position, portfolioId);
    }

    private Portfolio portfolio(ResultSet rs, int row) throws SQLException {
        return new Portfolio(
                rs.getObject("id", UUID.class), rs.getString("name"), rs.getString("owner_name"),
                rs.getString("base_currency"), rs.getBigDecimal("initial_cash"), rs.getBigDecimal("cash_balance"),
                rs.getLong("version"), rs.getTimestamp("created_at").toInstant(), rs.getTimestamp("updated_at").toInstant()
        );
    }

    private Security security(ResultSet rs, int row) throws SQLException {
        return new Security(
                rs.getObject("id", UUID.class), rs.getString("symbol"), rs.getString("name"),
                rs.getString("sector"), rs.getString("currency"), rs.getTimestamp("created_at").toInstant()
        );
    }

    private Position position(ResultSet rs, int row) throws SQLException {
        return new Position(
                rs.getObject("portfolio_id", UUID.class), rs.getObject("security_id", UUID.class),
                rs.getBigDecimal("quantity"), rs.getBigDecimal("average_cost"), rs.getBigDecimal("realized_pnl"),
                rs.getTimestamp("updated_at").toInstant()
        );
    }

    private PortfolioTransaction transaction(ResultSet rs, int row) throws SQLException {
        return new PortfolioTransaction(
                rs.getObject("id", UUID.class), rs.getObject("portfolio_id", UUID.class),
                rs.getObject("security_id", UUID.class), TransactionSide.valueOf(rs.getString("side")),
                rs.getBigDecimal("quantity"), rs.getBigDecimal("price"),
                TransactionStatus.valueOf(rs.getString("status")), rs.getString("rejection_reason"),
                rs.getTimestamp("occurred_at").toInstant(), rs.getTimestamp("processed_at").toInstant(),
                rs.getTimestamp("created_at").toInstant()
        );
    }
}

