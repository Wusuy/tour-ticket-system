package com.shuxia.tourticketsystem.service;

import com.shuxia.tourticketsystem.mq.message.OrderCreateMessage;

public interface OrderAsyncService {

    void createOrderByMessage(OrderCreateMessage message);
}

