package com.shuxia.tourticketsystem.service.impl;

import com.shuxia.tourticketsystem.entity.TicketOrder;
import com.shuxia.tourticketsystem.entity.Ticket;
import com.shuxia.tourticketsystem.enums.OrderStatusEnum;
import com.shuxia.tourticketsystem.mapper.TicketMapper;
import com.shuxia.tourticketsystem.mapper.TicketOrderMapper;
import com.shuxia.tourticketsystem.mq.message.OrderCreateMessage;
import com.shuxia.tourticketsystem.service.CacheService;
import com.shuxia.tourticketsystem.service.OrderAsyncService;
import com.shuxia.tourticketsystem.service.StockService;
import java.time.LocalDateTime;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrderAsyncServiceImpl implements OrderAsyncService {

    private static final Logger log = LoggerFactory.getLogger(OrderAsyncServiceImpl.class);

    private final TicketMapper ticketMapper;
    private final TicketOrderMapper ticketOrderMapper;
    private final StockService stockService;
    private final CacheService cacheService;

    public OrderAsyncServiceImpl(TicketMapper ticketMapper,
                                 TicketOrderMapper ticketOrderMapper,
                                 StockService stockService,
                                 CacheService cacheService) {
        this.ticketMapper = ticketMapper;
        this.ticketOrderMapper = ticketOrderMapper;
        this.stockService = stockService;
        this.cacheService = cacheService;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void createOrderByMessage(OrderCreateMessage message) {
        if (message == null || message.getOrderNo() == null || message.getRequestId() == null) {
            return;
        }
        if (ticketOrderMapper.selectByOrderNo(message.getOrderNo()) != null) {
            return;
        }
        if (ticketOrderMapper.selectByRequestId(message.getRequestId()) != null) {
            return;
        }

        try {
            int updatedRows = ticketMapper.deductStock(message.getTicketId(), message.getQuantity());
            if (updatedRows <= 0) {
                stockService.rollbackPreDeduct(message.getTicketId(), message.getUserId(), message.getQuantity(), message.getRequestId());
                log.error("Async order db stock deduction failed, orderNo={}", message.getOrderNo());
                return;
            }

            TicketOrder order = new TicketOrder();
            order.setRequestId(message.getRequestId());
            order.setOrderNo(message.getOrderNo());
            order.setUserId(message.getUserId());
            order.setTicketId(message.getTicketId());
            order.setQuantity(message.getQuantity());
            order.setTotalAmount(message.getTotalAmount());
            order.setStatus(OrderStatusEnum.PENDING_PAYMENT.name());
            order.setVersion(0);
            order.setCreateTime(message.getCreateTime() == null ? LocalDateTime.now() : message.getCreateTime());
            order.setUpdateTime(LocalDateTime.now());
            ticketOrderMapper.insert(order);
            Ticket ticket = ticketMapper.selectById(message.getTicketId());
            cacheService.invalidateTicketCache(message.getTicketId(), ticket == null ? null : ticket.getScenicId());
        } catch (DuplicateKeyException ex) {
            // Rollback DB deduction in rare duplicate race and let consumer treat it as idempotent.
            throw ex;
        } catch (Exception ex) {
            stockService.rollbackPreDeduct(message.getTicketId(), message.getUserId(), message.getQuantity(), message.getRequestId());
            log.error("Async order creation failed, orderNo={}", message.getOrderNo(), ex);
            throw ex;
        }
    }
}


