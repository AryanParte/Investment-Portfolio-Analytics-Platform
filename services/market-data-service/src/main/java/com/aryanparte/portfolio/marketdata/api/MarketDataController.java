package com.aryanparte.portfolio.marketdata.api;

import com.aryanparte.portfolio.marketdata.application.MarketDataApplicationService;
import com.aryanparte.portfolio.marketdata.domain.MarketPrice;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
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
@RequestMapping("/api/v1/market-prices")
public class MarketDataController {
    private final MarketDataApplicationService service;

    public MarketDataController(MarketDataApplicationService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public MarketPrice record(@Valid @RequestBody RecordPriceRequest request) {
        return service.recordPrice(
                request.securityId(), request.price(), request.observedAt(), request.source()
        );
    }

    @GetMapping("/latest")
    public List<MarketPrice> latestPrices(
            @RequestParam(defaultValue = "100") @Min(1) @Max(1000) int limit
    ) {
        return service.latestPrices(limit);
    }

    @GetMapping("/{securityId}/latest")
    public MarketPrice latest(@PathVariable UUID securityId) {
        return service.latest(securityId);
    }

    @GetMapping("/{securityId}/history")
    public List<MarketPrice> history(
            @PathVariable UUID securityId,
            @RequestParam(defaultValue = "250") @Min(1) @Max(5000) int limit
    ) {
        return service.history(securityId, limit);
    }

    public record RecordPriceRequest(
            @NotNull UUID securityId,
            @NotNull @DecimalMin(value = "0.0", inclusive = false) BigDecimal price,
            Instant observedAt,
            @NotBlank @Size(max = 40) String source
    ) {
    }
}

