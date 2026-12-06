package com.example.credit.infrastructure.outbox;

/** 消息投递端口：默认写日志（演示），messaging.type=kafka 时投递 Kafka。 */
public interface MessageSender {

    void send(String topic, String payload);
}
