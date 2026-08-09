package com.aryanparte.portfolio.transaction.application;

import com.aryanparte.portfolio.transaction.domain.TransactionEvent;

public interface TransactionEventPublisher {
    void publish(TransactionEvent event);
}

