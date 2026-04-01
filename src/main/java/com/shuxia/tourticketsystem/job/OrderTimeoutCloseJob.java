package com.shuxia.tourticketsystem.job;

import com.shuxia.tourticketsystem.service.OrderLifecycleService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class OrderTimeoutCloseJob {

    private static final Logger log = LoggerFactory.getLogger(OrderTimeoutCloseJob.class);

    private final OrderLifecycleService orderLifecycleService;

    public OrderTimeoutCloseJob(OrderLifecycleService orderLifecycleService) {
        this.orderLifecycleService = orderLifecycleService;
    }

    @Scheduled(fixedDelayString = "${order.timeout-scan-interval-ms:60000}")
    public void run() {
        int closedCount = orderLifecycleService.closeTimeoutOrders();
        if (closedCount > 0) {
            log.info("Timeout close job finished, closedCount={}", closedCount);
        }
    }
}

