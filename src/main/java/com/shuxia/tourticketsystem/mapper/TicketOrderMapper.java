package com.shuxia.tourticketsystem.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.shuxia.tourticketsystem.entity.TicketOrder;
import java.util.List;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

public interface TicketOrderMapper extends BaseMapper<TicketOrder> {

    @Select("select * from ticket_order where order_no = #{orderNo} limit 1")
    TicketOrder selectByOrderNo(@Param("orderNo") String orderNo);

    @Select("select * from ticket_order where request_id = #{requestId} limit 1")
    TicketOrder selectByRequestId(@Param("requestId") String requestId);

    @Select("select * from ticket_order where order_no = #{orderNo} limit 1 for update")
    TicketOrder selectByOrderNoForUpdate(@Param("orderNo") String orderNo);

    @Select("select coalesce(sum(quantity), 0) from ticket_order where user_id = #{userId} and ticket_id = #{ticketId} " +
            "and status in ('PENDING_PAYMENT', 'PAID', 'USED')")
    Integer sumPurchasedQuantity(@Param("userId") Long userId, @Param("ticketId") Long ticketId);

    @Select("select * from ticket_order where user_id = #{userId} order by create_time desc")
    List<TicketOrder> selectMyOrders(@Param("userId") Long userId);
}

