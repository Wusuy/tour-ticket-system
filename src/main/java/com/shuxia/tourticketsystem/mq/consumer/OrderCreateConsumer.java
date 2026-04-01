package com.shuxia.tourticketsystem.mq.consumer;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.shuxia.tourticketsystem.constant.KafkaTopicConstants;
import com.shuxia.tourticketsystem.mq.message.OrderCreateMessage;
import com.shuxia.tourticketsystem.service.OrderAsyncService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class OrderCreateConsumer {

    private static final Logger log = LoggerFactory.getLogger(OrderCreateConsumer.class);

    private final ObjectMapper objectMapper;
    private final OrderAsyncService orderAsyncService;

    public OrderCreateConsumer(ObjectMapper objectMapper, OrderAsyncService orderAsyncService) {
        this.objectMapper = objectMapper;
        this.orderAsyncService = orderAsyncService;
    }

    @KafkaListener(topics = KafkaTopicConstants.ORDER_CREATE_TOPIC)
    public void consume(String payload) {
        try {
            OrderCreateMessage message = objectMapper.readValue(payload, OrderCreateMessage.class);
            orderAsyncService.createOrderByMessage(message);
        } catch (DuplicateKeyException ex) {
            log.info("Duplicate order create message consumed idempotently, payload={}", payload);
        } catch (Exception ex) {
            log.error("Order create message consume failed, payload={}", payload, ex);
        }
    }
}


