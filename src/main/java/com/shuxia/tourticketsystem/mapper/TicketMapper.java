package com.shuxia.tourticketsystem.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.shuxia.tourticketsystem.entity.Ticket;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

public interface TicketMapper extends BaseMapper<Ticket> {

    @Update("update ticket set available_stock = available_stock - #{quantity}, update_time = now() " +
            "where id = #{ticketId} and available_stock >= #{quantity}")
    int deductStock(@Param("ticketId") Long ticketId, @Param("quantity") Integer quantity);

    @Update("update ticket set available_stock = available_stock + #{quantity}, update_time = now() where id = #{ticketId}")
    int restoreStock(@Param("ticketId") Long ticketId, @Param("quantity") Integer quantity);
}

