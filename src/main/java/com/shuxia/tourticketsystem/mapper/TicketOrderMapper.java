package com.shuxia.tourticketsystem.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.shuxia.tourticketsystem.entity.TicketOrder;
import java.time.LocalDateTime;
import java.util.List;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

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

    @Update("update ticket_order set status = #{toStatus}, pay_time = #{payTime}, version = version + 1, update_time = now() " +
            "where id = #{orderId} and status = #{fromStatus} and version = #{version}")
    int transitionToPaid(@Param("orderId") Long orderId,
                         @Param("fromStatus") String fromStatus,
                         @Param("toStatus") String toStatus,
                         @Param("payTime") LocalDateTime payTime,
                         @Param("version") Integer version);

    @Update("update ticket_order set status = #{toStatus}, close_time = #{closeTime}, version = version + 1, update_time = now() " +
            "where id = #{orderId} and status = #{fromStatus} and version = #{version}")
    int transitionToClosed(@Param("orderId") Long orderId,
                           @Param("fromStatus") String fromStatus,
                           @Param("toStatus") String toStatus,
                           @Param("closeTime") LocalDateTime closeTime,
                           @Param("version") Integer version);

    @Update("update ticket_order set status = #{toStatus}, verify_time = #{verifyTime}, version = version + 1, update_time = now() " +
            "where id = #{orderId} and status = #{fromStatus} and version = #{version}")
    int transitionToUsed(@Param("orderId") Long orderId,
                         @Param("fromStatus") String fromStatus,
                         @Param("toStatus") String toStatus,
                         @Param("verifyTime") LocalDateTime verifyTime,
                         @Param("version") Integer version);

    @Select("select * from ticket_order where status = 'PENDING_PAYMENT' and create_time <= #{deadline}")
    List<TicketOrder> selectTimeoutPendingOrders(@Param("deadline") LocalDateTime deadline);
}

