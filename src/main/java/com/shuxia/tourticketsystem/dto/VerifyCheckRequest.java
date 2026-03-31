package com.shuxia.tourticketsystem.dto;

import jakarta.validation.constraints.NotBlank;

public class VerifyCheckRequest {

    @NotBlank(message = "orderNo is required")
    private String orderNo;

    public String getOrderNo() {
        return orderNo;
    }

    public void setOrderNo(String orderNo) {
        this.orderNo = orderNo;
    }
}

