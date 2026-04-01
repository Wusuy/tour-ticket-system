package com.shuxia.tourticketsystem.mq.producer;

import com.shuxia.tourticketsystem.mq.message.OrderCreateMessage;

public interface OrderProducer {

    void sendOrderCreateMessage(OrderCreateMessage message);
}

