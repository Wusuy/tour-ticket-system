package com.shuxia.tourticketsystem.controller;

import com.shuxia.tourticketsystem.common.result.Result;
import com.shuxia.tourticketsystem.dto.OrderCreateRequest;
import com.shuxia.tourticketsystem.dto.OrderPayRequest;
import com.shuxia.tourticketsystem.service.OrderLifecycleService;
import com.shuxia.tourticketsystem.service.OrderService;
import com.shuxia.tourticketsystem.utils.UserContext;
import com.shuxia.tourticketsystem.vo.OrderVO;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/order")
public class OrderController {

    private final OrderService orderService;
    private final OrderLifecycleService orderLifecycleService;

    public OrderController(OrderService orderService, OrderLifecycleService orderLifecycleService) {
        this.orderService = orderService;
        this.orderLifecycleService = orderLifecycleService;
    }

    @PostMapping("/create")
    public Result<OrderVO> create(@Valid @RequestBody OrderCreateRequest request) {
        return Result.success(orderService.createOrder(UserContext.getUserId(), request));
    }

    @GetMapping("/my")
    public Result<List<OrderVO>> myOrders() {
        return Result.success(orderService.listMyOrders(UserContext.getUserId()));
    }

    @GetMapping("/{orderNo}")
    public Result<OrderVO> detail(@PathVariable String orderNo) {
        return Result.success(orderService.getOrderDetail(UserContext.getUserId(), orderNo));
    }

    @PostMapping("/pay")
    public Result<OrderVO> pay(@Valid @RequestBody OrderPayRequest request) {
        return Result.success(orderService.payOrder(UserContext.getUserId(), request));
    }

    @PostMapping("/close/timeout/run")
    public Result<Integer> runTimeoutCloseOnce() {
        return Result.success(orderLifecycleService.closeTimeoutOrders());
    }
}

