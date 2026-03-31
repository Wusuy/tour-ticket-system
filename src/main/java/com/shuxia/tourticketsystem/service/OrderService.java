package com.shuxia.tourticketsystem.service;

import com.shuxia.tourticketsystem.dto.OrderCreateRequest;
import com.shuxia.tourticketsystem.dto.OrderPayRequest;
import com.shuxia.tourticketsystem.vo.OrderVO;
import java.util.List;

public interface OrderService {

    OrderVO createOrder(Long userId, OrderCreateRequest request);

    List<OrderVO> listMyOrders(Long userId);

    OrderVO getOrderDetail(Long userId, String orderNo);

    OrderVO payOrder(Long userId, OrderPayRequest request);
}

