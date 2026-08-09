#!/bin/sh
set -eu

create_topic() {
  /opt/kafka/bin/kafka-topics.sh \
    --bootstrap-server kafka:29092 \
    --create \
    --if-not-exists \
    --topic "$1" \
    --partitions "$2" \
    --replication-factor 1
}

create_topic portfolio.transactions.v1 6
create_topic market.prices.v1 6
create_topic portfolio.analytics.refresh.v1 3
create_topic portfolio.dead-letter.v1 3

