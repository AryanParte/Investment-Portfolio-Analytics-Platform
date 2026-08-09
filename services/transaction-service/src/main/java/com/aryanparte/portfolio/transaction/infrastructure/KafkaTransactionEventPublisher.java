package com.aryanparte.portfolio.transaction.infrastructure;

import com.aryanparte.portfolio.transaction.application.TransactionEventPublisher;
import com.aryanparte.portfolio.transaction.domain.TransactionEvent;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Component
public class KafkaTransactionEventPublisher implements TransactionEventPublisher {
    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final String topic;

    public KafkaTransactionEventPublisher(
            KafkaTemplate<String, Object> kafkaTemplate,
            @Value("${portfolio.kafka.transaction-topic}") String topic
    ) {
        this.kafkaTemplate = kafkaTemplate;
        this.topic = topic;
    }

    @Override
    public void publish(TransactionEvent event) {
        Runnable send = () -> kafkaTemplate.send(
                topic, event.transaction().portfolioId().toString(), event
        );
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
