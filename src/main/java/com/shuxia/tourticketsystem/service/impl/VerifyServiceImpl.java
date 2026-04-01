package com.shuxia.tourticketsystem.service.impl;

import com.shuxia.tourticketsystem.dto.VerifyCheckRequest;
import com.shuxia.tourticketsystem.entity.TicketOrder;
import com.shuxia.tourticketsystem.entity.TicketVerifyRecord;
import com.shuxia.tourticketsystem.enums.OrderStatusEnum;
import com.shuxia.tourticketsystem.exception.BizException;
import com.shuxia.tourticketsystem.mapper.TicketOrderMapper;
import com.shuxia.tourticketsystem.mapper.TicketVerifyRecordMapper;
import com.shuxia.tourticketsystem.service.VerifyService;
import com.shuxia.tourticketsystem.vo.VerifyResultVO;
import java.time.LocalDateTime;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class VerifyServiceImpl implements VerifyService {

    private final TicketOrderMapper ticketOrderMapper;
    private final TicketVerifyRecordMapper ticketVerifyRecordMapper;

    public VerifyServiceImpl(TicketOrderMapper ticketOrderMapper, TicketVerifyRecordMapper ticketVerifyRecordMapper) {
        this.ticketOrderMapper = ticketOrderMapper;
        this.ticketVerifyRecordMapper = ticketVerifyRecordMapper;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public VerifyResultVO check(Long verifierId, VerifyCheckRequest request) {
        TicketOrder order = ticketOrderMapper.selectByOrderNo(request.getOrderNo());
        if (order == null) {
            throw new BizException(404, "Order not found");
        }
        if (!OrderStatusEnum.PAID.name().equals(order.getStatus())) {
            if (OrderStatusEnum.USED.name().equals(order.getStatus())) {
                throw new BizException("Order already verified");
            }
            if (OrderStatusEnum.CLOSED.name().equals(order.getStatus())) {
                throw new BizException("Closed order cannot be verified");
            }
            if (OrderStatusEnum.CANCELED.name().equals(order.getStatus())) {
                throw new BizException("Canceled order cannot be verified");
            }
            throw new BizException("Only paid orders can be verified");
        }

        LocalDateTime now = LocalDateTime.now();
        int updated = ticketOrderMapper.transitionToUsed(
                order.getId(),
                OrderStatusEnum.PAID.name(),
                OrderStatusEnum.USED.name(),
                now,
                order.getVersion()
        );
        if (updated <= 0) {
            throw new BizException("Order status changed, verification rejected");
        }

        try {
            TicketVerifyRecord record = new TicketVerifyRecord();
            record.setOrderId(order.getId());
            record.setOrderNo(order.getOrderNo());
            record.setVerifierId(verifierId);
            record.setVerifyTime(now);
            record.setVerifyChannel("MANUAL");
            record.setRemark("phase5 verify");
            record.setCreateTime(now);
            ticketVerifyRecordMapper.insert(record);
        } catch (DuplicateKeyException ex) {
            throw new BizException("Order already verified");
        }

        VerifyResultVO vo = new VerifyResultVO();
        vo.setOrderNo(order.getOrderNo());
        vo.setStatus(OrderStatusEnum.USED.name());
        vo.setVerifyTime(now);
        return vo;
    }
}


