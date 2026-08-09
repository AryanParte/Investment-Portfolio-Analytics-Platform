package com.aryanparte.portfolio.marketdata.domain;

import java.util.UUID;

public record SecurityRef(UUID id, String symbol, String currency) {
}

