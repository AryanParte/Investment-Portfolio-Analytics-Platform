package com.aryanparte.portfolio.transaction.api;

import com.aryanparte.portfolio.transaction.application.PortfolioApplicationService;
import com.aryanparte.portfolio.transaction.domain.Portfolio;
import com.aryanparte.portfolio.transaction.domain.PortfolioTransaction;
import com.aryanparte.portfolio.transaction.domain.Position;
import com.aryanparte.portfolio.transaction.domain.Security;
import com.aryanparte.portfolio.transaction.domain.TransactionSide;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
public class PortfolioController {
    private final PortfolioApplicationService service;

    public PortfolioController(PortfolioApplicationService service) {
        this.service = service;
    }

    @PostMapping("/portfolios")
    @ResponseStatus(HttpStatus.CREATED)
    public Portfolio createPortfolio(@Valid @RequestBody CreatePortfolioRequest request) {
        return service.createPortfolio(
                request.name(), request.ownerName(), request.baseCurrency(), request.initialCash()
        );
    }

    @GetMapping("/portfolios/{portfolioId}")
    public Portfolio getPortfolio(@PathVariable UUID portfolioId) {
        return service.getPortfolio(portfolioId);
    }

    @GetMapping("/portfolios/{portfolioId}/positions")
    public List<Position> getPositions(@PathVariable UUID portfolioId) {
        return service.getPositions(portfolioId);
    }

    @GetMapping("/portfolios/{portfolioId}/transactions")
    public List<PortfolioTransaction> getTransactions(
            @PathVariable UUID portfolioId,
            @RequestParam(defaultValue = "50") @Min(1) @Max(500) int limit
    ) {
        return service.getTransactions(portfolioId, limit);
    }

    @PostMapping("/portfolios/{portfolioId}/transactions")
    @ResponseStatus(HttpStatus.CREATED)
    public PortfolioTransaction submitTransaction(
            @PathVariable UUID portfolioId,
            @Valid @RequestBody SubmitTransactionRequest request
    ) {
        return service.submitTransaction(
                portfolioId, request.securityId(), request.side(), request.quantity(), request.price(),
                request.occurredAt() == null ? Instant.now() : request.occurredAt()
        );
    }

    @PostMapping("/securities")
    @ResponseStatus(HttpStatus.CREATED)
    public Security createSecurity(@Valid @RequestBody CreateSecurityRequest request) {
        return service.createSecurity(
                request.symbol(), request.name(), request.sector(), request.currency()
        );
    }

    public record CreatePortfolioRequest(
            @NotBlank @Size(max = 120) String name,
            @NotBlank @Size(max = 120) String ownerName,
            @NotBlank @Pattern(regexp = "^[A-Z]{3}$") String baseCurrency,
            @NotNull @DecimalMin(value = "0.0", inclusive = false) BigDecimal initialCash
    ) {
    }

    public record CreateSecurityRequest(
            @NotBlank @Pattern(regexp = "^[A-Za-z0-9.-]{1,20}$") String symbol,
            @NotBlank @Size(max = 160) String name,
            @NotBlank @Size(max = 80) String sector,
            @NotBlank @Pattern(regexp = "^[A-Z]{3}$") String currency
    ) {
    }

    public record SubmitTransactionRequest(
            @NotNull UUID securityId,
            @NotNull TransactionSide side,
            @NotNull @DecimalMin(value = "0.0", inclusive = false) BigDecimal quantity,
            @NotNull @DecimalMin(value = "0.0", inclusive = false) BigDecimal price,
            Instant occurredAt
    ) {
    }
}

