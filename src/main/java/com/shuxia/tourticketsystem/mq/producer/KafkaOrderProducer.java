package com.shuxia.tourticketsystem.mq.producer;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.shuxia.tourticketsystem.constant.KafkaTopicConstants;
import com.shuxia.tourticketsystem.exception.BizException;
import com.shuxia.tourticketsystem.mq.message.OrderCreateMessage;
import java.util.concurrent.TimeUnit;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
public class KafkaOrderProducer implements OrderProducer {

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;

    public KafkaOrderProducer(KafkaTemplate<String, String> kafkaTemplate, ObjectMapper objectMapper) {
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
    }

    @Override
    public void sendOrderCreateMessage(OrderCreateMessage message) {
        try {
            String payload = objectMapper.writeValueAsString(message);
            kafkaTemplate.send(KafkaTopicConstants.ORDER_CREATE_TOPIC, message.getOrderNo(), payload)
                    .get(2, TimeUnit.SECONDS);
        } catch (JsonProcessingException ex) {
            throw new BizException("Failed to serialize order message");
        } catch (Exception ex) {
            throw new BizException("Kafka send failed");
        }
    }
}

