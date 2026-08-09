package com.aryanparte.portfolio.marketdata.infrastructure;

import com.aryanparte.portfolio.marketdata.application.MarketPricePublisher;
import com.aryanparte.portfolio.marketdata.domain.MarketPriceEvent;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Component
public class KafkaMarketPricePublisher implements MarketPricePublisher {
    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final String topic;

    public KafkaMarketPricePublisher(
            KafkaTemplate<String, Object> kafkaTemplate,
            @Value("${portfolio.kafka.market-price-topic}") String topic
    ) {
        this.kafkaTemplate = kafkaTemplate;
        this.topic = topic;
    }

    @Override
    public void publish(MarketPriceEvent event) {
        Runnable send = () -> kafkaTemplate.send(topic, event.price().securityId().toString(), event);
        if (TransactionSynchronizationManager.isActualTransactionActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    send.run();
                }
            });
        } else {
            send.run();
        }
    }
}

