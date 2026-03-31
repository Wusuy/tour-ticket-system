package com.shuxia.tourticketsystem.service.impl;

import com.shuxia.tourticketsystem.dto.OrderCreateRequest;
import com.shuxia.tourticketsystem.dto.OrderPayRequest;
import com.shuxia.tourticketsystem.entity.Ticket;
import com.shuxia.tourticketsystem.entity.TicketOrder;
import com.shuxia.tourticketsystem.enums.OrderStatusEnum;
import com.shuxia.tourticketsystem.exception.BizException;
import com.shuxia.tourticketsystem.mapper.TicketMapper;
import com.shuxia.tourticketsystem.mapper.TicketOrderMapper;
import com.shuxia.tourticketsystem.service.OrderService;
import com.shuxia.tourticketsystem.service.StockService;
import com.shuxia.tourticketsystem.utils.OrderNoGenerator;
import com.shuxia.tourticketsystem.vo.OrderVO;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrderServiceImpl implements OrderService {

    private final TicketMapper ticketMapper;
    private final TicketOrderMapper ticketOrderMapper;
    private final StockService stockService;

    public OrderServiceImpl(TicketMapper ticketMapper, TicketOrderMapper ticketOrderMapper, StockService stockService) {
        this.ticketMapper = ticketMapper;
        this.ticketOrderMapper = ticketOrderMapper;
        this.stockService = stockService;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public OrderVO createOrder(Long userId, OrderCreateRequest request) {
        if (request.getQuantity() == null || request.getQuantity() <= 0) {
            throw new BizException("quantity must be greater than 0");
        }

        Ticket ticket = ticketMapper.selectById(request.getTicketId());
        if (ticket == null) {
            throw new BizException(404, "Ticket not found");
        }
        if (!Objects.equals(ticket.getStatus(), 1)) {
            throw new BizException("Ticket is not available");
        }

        LocalDateTime now = LocalDateTime.now();
        if (ticket.getSaleStartTime() != null && now.isBefore(ticket.getSaleStartTime())) {
            throw new BizException("Ticket sale has not started");
        }
        if (ticket.getSaleEndTime() != null && now.isAfter(ticket.getSaleEndTime())) {
            throw new BizException("Ticket sale is closed");
        }

        Integer purchased = ticketOrderMapper.sumPurchasedQuantity(userId, ticket.getId());
        int alreadyPurchased = purchased == null ? 0 : purchased;
        if (ticket.getLimitPerUser() != null && alreadyPurchased + request.getQuantity() > ticket.getLimitPerUser()) {
            throw new BizException("Purchase limit exceeded");
        }

        stockService.preDeductStock(ticket.getId(), userId, request.getQuantity());
        try {
            int updatedRows = ticketMapper.deductStock(ticket.getId(), request.getQuantity());
            if (updatedRows <= 0) {
                throw new BizException("Insufficient stock");
            }

            TicketOrder order = new TicketOrder();
            order.setOrderNo(OrderNoGenerator.generate());
            order.setUserId(userId);
            order.setTicketId(ticket.getId());
            order.setQuantity(request.getQuantity());
            order.setTotalAmount(ticket.getPrice().multiply(BigDecimal.valueOf(request.getQuantity())));
            order.setStatus(OrderStatusEnum.PENDING_PAYMENT.name());
            order.setVersion(0);
            order.setCreateTime(now);
            order.setUpdateTime(now);
            ticketOrderMapper.insert(order);
            return toVO(order);
        } catch (Exception ex) {
            stockService.rollbackPreDeduct(ticket.getId(), userId, request.getQuantity());
            if (ex instanceof BizException) {
                throw (BizException) ex;
            }
            throw new BizException("Order creation failed");
        }
    }

    @Override
    public List<OrderVO> listMyOrders(Long userId) {
        return ticketOrderMapper.selectMyOrders(userId).stream().map(this::toVO).collect(Collectors.toList());
    }

    @Override
    public OrderVO getOrderDetail(Long userId, String orderNo) {
        TicketOrder order = ticketOrderMapper.selectByOrderNo(orderNo);
        if (order == null) {
            throw new BizException(404, "Order not found");
        }
        if (!Objects.equals(order.getUserId(), userId)) {
            throw new BizException(403, "You can only view your own orders");
        }
        return toVO(order);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public OrderVO payOrder(Long userId, OrderPayRequest request) {
        TicketOrder order = ticketOrderMapper.selectByOrderNoForUpdate(request.getOrderNo());
        if (order == null) {
            throw new BizException(404, "Order not found");
        }
        if (!Objects.equals(order.getUserId(), userId)) {
            throw new BizException(403, "You can only pay your own orders");
        }
        if (!OrderStatusEnum.PENDING_PAYMENT.name().equals(order.getStatus())) {
            throw new BizException("Only pending payment orders can be paid");
        }
        LocalDateTime now = LocalDateTime.now();
        order.setStatus(OrderStatusEnum.PAID.name());
        order.setPayTime(now);
        order.setUpdateTime(now);
        ticketOrderMapper.updateById(order);
        return toVO(order);
    }

    private OrderVO toVO(TicketOrder order) {
        OrderVO vo = new OrderVO();
        vo.setOrderNo(order.getOrderNo());
        vo.setTicketId(order.getTicketId());
        vo.setQuantity(order.getQuantity());
        vo.setTotalAmount(order.getTotalAmount());
        vo.setStatus(order.getStatus());
        vo.setPayTime(order.getPayTime());
        vo.setVerifyTime(order.getVerifyTime());
        vo.setCreateTime(order.getCreateTime());
        return vo;
    }
}

