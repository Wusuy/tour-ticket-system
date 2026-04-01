package com.shuxia.tourticketsystem.service.impl;

import com.shuxia.tourticketsystem.dto.OrderCreateRequest;
import com.shuxia.tourticketsystem.dto.OrderPayRequest;
import com.shuxia.tourticketsystem.entity.Ticket;
import com.shuxia.tourticketsystem.entity.TicketOrder;
import com.shuxia.tourticketsystem.enums.OrderStatusEnum;
import com.shuxia.tourticketsystem.exception.BizException;
import com.shuxia.tourticketsystem.mapper.TicketMapper;
import com.shuxia.tourticketsystem.mapper.TicketOrderMapper;
import com.shuxia.tourticketsystem.mq.message.OrderCreateMessage;
import com.shuxia.tourticketsystem.mq.producer.OrderProducer;
import com.shuxia.tourticketsystem.service.OrderService;
import com.shuxia.tourticketsystem.service.StockService;
import com.shuxia.tourticketsystem.utils.OrderNoGenerator;
import com.shuxia.tourticketsystem.vo.OrderVO;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrderServiceImpl implements OrderService {

    private final TicketMapper ticketMapper;
    private final TicketOrderMapper ticketOrderMapper;
    private final StockService stockService;
    private final OrderProducer orderProducer;

    public OrderServiceImpl(TicketMapper ticketMapper,
                            TicketOrderMapper ticketOrderMapper,
                            StockService stockService,
                            OrderProducer orderProducer) {
        this.ticketMapper = ticketMapper;
        this.ticketOrderMapper = ticketOrderMapper;
        this.stockService = stockService;
        this.orderProducer = orderProducer;
    }

    @Override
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

        String requestId = UUID.randomUUID().toString().replace("-", "");
        String orderNo = OrderNoGenerator.generate();
        BigDecimal totalAmount = ticket.getPrice().multiply(BigDecimal.valueOf(request.getQuantity()));

        stockService.preDeductStock(ticket.getId(), userId, request.getQuantity());
        try {
            OrderCreateMessage message = new OrderCreateMessage();
            message.setRequestId(requestId);
            message.setOrderNo(orderNo);
            message.setUserId(userId);
            message.setTicketId(ticket.getId());
            message.setQuantity(request.getQuantity());
            message.setTotalAmount(totalAmount);
            message.setCreateTime(now);
            orderProducer.sendOrderCreateMessage(message);

            OrderVO response = new OrderVO();
            response.setOrderNo(orderNo);
            response.setTicketId(ticket.getId());
            response.setQuantity(request.getQuantity());
            response.setTotalAmount(totalAmount);
            response.setStatus("PROCESSING");
            response.setMessage("Order accepted and processing");
            response.setCreateTime(now);
            return response;
        } catch (Exception ex) {
            stockService.rollbackPreDeduct(ticket.getId(), userId, request.getQuantity(), requestId);
            if (ex instanceof BizException) {
                throw (BizException) ex;
            }
            throw new BizException("Order request failed");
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
            throw new BizException(404, "Order not found or still processing");
        }
        if (!Objects.equals(order.getUserId(), userId)) {
            throw new BizException(403, "You can only view your own orders");
        }
        return toVO(order);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public OrderVO payOrder(Long userId, OrderPayRequest request) {
        TicketOrder order = ticketOrderMapper.selectByOrderNo(request.getOrderNo());
        if (order == null) {
            throw new BizException(404, "Order not found");
        }
        if (!Objects.equals(order.getUserId(), userId)) {
            throw new BizException(403, "You can only pay your own orders");
        }
        if (!OrderStatusEnum.PENDING_PAYMENT.name().equals(order.getStatus())) {
            if (OrderStatusEnum.CLOSED.name().equals(order.getStatus())) {
                throw new BizException("Closed order cannot be paid");
            }
            throw new BizException("Only pending payment orders can be paid");
        }

        LocalDateTime now = LocalDateTime.now();
        int updated = ticketOrderMapper.transitionToPaid(
                order.getId(),
                OrderStatusEnum.PENDING_PAYMENT.name(),
                OrderStatusEnum.PAID.name(),
                now,
                order.getVersion()
        );
        if (updated <= 0) {
            throw new BizException("Order status changed, please retry");
        }
        order.setStatus(OrderStatusEnum.PAID.name());
        order.setPayTime(now);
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

