package com.shuxia.tourticketsystem.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.shuxia.tourticketsystem.entity.Ticket;
import com.shuxia.tourticketsystem.exception.BizException;
import com.shuxia.tourticketsystem.mapper.TicketMapper;
import com.shuxia.tourticketsystem.service.TicketService;
import com.shuxia.tourticketsystem.vo.TicketVO;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;

@Service
public class TicketServiceImpl implements TicketService {

    private final TicketMapper ticketMapper;

    public TicketServiceImpl(TicketMapper ticketMapper) {
        this.ticketMapper = ticketMapper;
    }

    @Override
    public List<TicketVO> listByScenicId(Long scenicId) {
        if (scenicId == null) {
            throw new BizException("scenicId is required");
        }
        List<Ticket> tickets = ticketMapper.selectList(new LambdaQueryWrapper<Ticket>()
                .eq(Ticket::getScenicId, scenicId)
                .eq(Ticket::getStatus, 1)
                .orderByAsc(Ticket::getId));
        return tickets.stream().map(this::toVO).collect(Collectors.toList());
    }

    @Override
    public TicketVO getTicketDetail(Long ticketId) {
        Ticket ticket = ticketMapper.selectById(ticketId);
        if (ticket == null || ticket.getStatus() == null || ticket.getStatus() != 1) {
            throw new BizException(404, "Ticket not found or unavailable");
        }
        return toVO(ticket);
    }

    private TicketVO toVO(Ticket ticket) {
        TicketVO vo = new TicketVO();
        vo.setId(ticket.getId());
        vo.setScenicId(ticket.getScenicId());
        vo.setTicketName(ticket.getTicketName());
        vo.setTicketType(ticket.getTicketType());
        vo.setPrice(ticket.getPrice());
        vo.setAvailableStock(ticket.getAvailableStock());
        vo.setLimitPerUser(ticket.getLimitPerUser());
        vo.setSaleStartTime(ticket.getSaleStartTime());
        vo.setSaleEndTime(ticket.getSaleEndTime());
        vo.setVisitDate(ticket.getVisitDate());
        return vo;
    }
}

