package com.shuxia.tourticketsystem.service.impl;

import com.shuxia.tourticketsystem.entity.Ticket;
import com.shuxia.tourticketsystem.entity.TicketOrder;
import com.shuxia.tourticketsystem.enums.OrderStatusEnum;
import com.shuxia.tourticketsystem.mapper.TicketMapper;
import com.shuxia.tourticketsystem.mapper.TicketOrderMapper;
import com.shuxia.tourticketsystem.service.CacheService;
import com.shuxia.tourticketsystem.service.OrderLifecycleService;
import com.shuxia.tourticketsystem.service.StockService;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrderLifecycleServiceImpl implements OrderLifecycleService {

    private final TicketOrderMapper ticketOrderMapper;
    private final TicketMapper ticketMapper;
    private final StockService stockService;
    private final CacheService cacheService;

    @Value("${order.timeout-minutes:15}")
    private int timeoutMinutes;

    public OrderLifecycleServiceImpl(TicketOrderMapper ticketOrderMapper,
                                     TicketMapper ticketMapper,
                                     StockService stockService,
                                     CacheService cacheService) {
        this.ticketOrderMapper = ticketOrderMapper;
        this.ticketMapper = ticketMapper;
        this.stockService = stockService;
        this.cacheService = cacheService;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int closeTimeoutOrders() {
        LocalDateTime deadline = LocalDateTime.now().minusMinutes(timeoutMinutes);
        List<TicketOrder> timeoutOrders = ticketOrderMapper.selectTimeoutPendingOrders(deadline);
        int closedCount = 0;
        for (TicketOrder order : timeoutOrders) {
            if (closeSingleTimeoutOrder(order) > 0) {
                closedCount++;
            }
        }
        return closedCount;
    }

    private int closeSingleTimeoutOrder(TicketOrder order) {
        int updated = ticketOrderMapper.transitionToClosed(
                order.getId(),
                OrderStatusEnum.PENDING_PAYMENT.name(),
                OrderStatusEnum.CLOSED.name(),
                LocalDateTime.now(),
                order.getVersion()
        );
        if (updated <= 0) {
            return 0;
        }

        ticketMapper.restoreStock(order.getTicketId(), order.getQuantity());
        stockService.rollbackPreDeduct(order.getTicketId(), order.getUserId(), order.getQuantity(), order.getRequestId());

        Ticket ticket = ticketMapper.selectById(order.getTicketId());
        cacheService.invalidateTicketCache(order.getTicketId(), ticket == null ? null : ticket.getScenicId());
        return 1;
    }
}


