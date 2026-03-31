package com.shuxia.tourticketsystem.controller;

import com.shuxia.tourticketsystem.common.result.Result;
import com.shuxia.tourticketsystem.service.StockService;
import com.shuxia.tourticketsystem.vo.StockInfoVO;
import com.shuxia.tourticketsystem.vo.StockPreloadVO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/stock")
public class StockController {

    private final StockService stockService;

    public StockController(StockService stockService) {
        this.stockService = stockService;
    }

    @PostMapping("/preload/all")
    public Result<StockPreloadVO> preloadAll() {
        return Result.success(stockService.preloadAll());
    }

    @GetMapping("/{ticketId}")
    public Result<StockInfoVO> getStock(@PathVariable Long ticketId) {
        return Result.success(stockService.getRedisStock(ticketId));
    }
}

