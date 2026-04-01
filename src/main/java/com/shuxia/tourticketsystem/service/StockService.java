package com.shuxia.tourticketsystem.service;

import com.shuxia.tourticketsystem.vo.StockInfoVO;
import com.shuxia.tourticketsystem.vo.StockPreloadVO;

public interface StockService {

    StockPreloadVO preloadAll();

    StockInfoVO getRedisStock(Long ticketId);

    void preDeductStock(Long ticketId, Long userId, Integer quantity);

    void rollbackPreDeduct(Long ticketId, Long userId, Integer quantity);

    void rollbackPreDeduct(Long ticketId, Long userId, Integer quantity, String requestId);
}

