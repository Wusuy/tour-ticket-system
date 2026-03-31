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
        TicketOrder order = ticketOrderMapper.selectByOrderNoForUpdate(request.getOrderNo());
        if (order == null) {
            throw new BizException(404, "Order not found");
        }
        if (!OrderStatusEnum.PAID.name().equals(order.getStatus())) {
            if (OrderStatusEnum.USED.name().equals(order.getStatus())) {
                throw new BizException("Order already verified");
            }
            throw new BizException("Only paid orders can be verified");
        }

        LocalDateTime now = LocalDateTime.now();
        order.setStatus(OrderStatusEnum.USED.name());
        order.setVerifyTime(now);
        order.setUpdateTime(now);
        ticketOrderMapper.updateById(order);

        TicketVerifyRecord record = new TicketVerifyRecord();
        record.setOrderId(order.getId());
        record.setOrderNo(order.getOrderNo());
        record.setVerifierId(verifierId);
        record.setVerifyTime(now);
        record.setVerifyChannel("MANUAL");
        record.setRemark("phase2 verify");
        record.setCreateTime(now);
        ticketVerifyRecordMapper.insert(record);

        VerifyResultVO vo = new VerifyResultVO();
        vo.setOrderNo(order.getOrderNo());
        vo.setStatus(order.getStatus());
        vo.setVerifyTime(now);
        return vo;
    }
}


