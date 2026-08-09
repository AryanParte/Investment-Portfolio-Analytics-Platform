package com.aryanparte.portfolio.marketdata.application;

import com.aryanparte.portfolio.marketdata.domain.MarketPriceEvent;

public interface MarketPricePublisher {
    void publish(MarketPriceEvent event);
}

