package com.shuxia.tourticketsystem.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.shuxia.tourticketsystem.entity.Ticket;
import com.shuxia.tourticketsystem.exception.BizException;
import com.shuxia.tourticketsystem.mapper.TicketMapper;
import com.shuxia.tourticketsystem.service.StockService;
import com.shuxia.tourticketsystem.utils.RedisKeyUtil;
import com.shuxia.tourticketsystem.vo.StockInfoVO;
import com.shuxia.tourticketsystem.vo.StockPreloadVO;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.TimeUnit;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

@Service
public class StockServiceImpl implements StockService {

    private static final long LUA_SUCCESS = 1L;
    private static final long LUA_INSUFFICIENT_STOCK = 0L;
    private static final long LUA_DUPLICATE_ORDER = -1L;
    private static final long LUA_STOCK_NOT_PRELOADED = -2L;

    private final TicketMapper ticketMapper;
    private final StringRedisTemplate stringRedisTemplate;
    private final DefaultRedisScript<Long> orderPrecheckScript;

    public StockServiceImpl(TicketMapper ticketMapper, StringRedisTemplate stringRedisTemplate) {
        this.ticketMapper = ticketMapper;
        this.stringRedisTemplate = stringRedisTemplate;
        this.orderPrecheckScript = new DefaultRedisScript<>();
        this.orderPrecheckScript.setLocation(new ClassPathResource("lua/order_precheck.lua"));
        this.orderPrecheckScript.setResultType(Long.class);
    }

    @Override
    public StockPreloadVO preloadAll() {
        List<Ticket> tickets = ticketMapper.selectList(new LambdaQueryWrapper<Ticket>()
                .eq(Ticket::getStatus, 1));
        for (Ticket ticket : tickets) {
            String stockKey = RedisKeyUtil.ticketStockKey(ticket.getId());
            String userOrderKey = RedisKeyUtil.ticketOrderUserKey(ticket.getId());
            stringRedisTemplate.opsForValue().set(stockKey, String.valueOf(ticket.getAvailableStock()));
            stringRedisTemplate.delete(userOrderKey);
        }
        StockPreloadVO vo = new StockPreloadVO();
        vo.setCount(tickets.size());
        vo.setMessage("Stock preloaded successfully");
        return vo;
    }

    @Override
    public StockInfoVO getRedisStock(Long ticketId) {
        String stock = stringRedisTemplate.opsForValue().get(RedisKeyUtil.ticketStockKey(ticketId));
        if (stock == null) {
            throw new BizException(404, "Stock not preloaded");
        }
        StockInfoVO vo = new StockInfoVO();
        vo.setTicketId(ticketId);
        vo.setStock(Long.parseLong(stock));
        return vo;
    }

    @Override
    public void preDeductStock(Long ticketId, Long userId, Integer quantity) {
        long code = stringRedisTemplate.execute(
                orderPrecheckScript,
                Arrays.asList(RedisKeyUtil.ticketStockKey(ticketId), RedisKeyUtil.ticketOrderUserKey(ticketId)),
                String.valueOf(userId),
                String.valueOf(quantity)
        );
        if (code == LUA_SUCCESS) {
            return;
        }
        if (code == LUA_INSUFFICIENT_STOCK) {
            throw new BizException("Insufficient stock");
        }
        if (code == LUA_DUPLICATE_ORDER) {
            throw new BizException("Duplicate order not allowed");
        }
        if (code == LUA_STOCK_NOT_PRELOADED) {
            throw new BizException("Stock not preloaded");
        }
        throw new BizException("Stock precheck failed");
    }

    @Override
    public void rollbackPreDeduct(Long ticketId, Long userId, Integer quantity) {
        doRollback(ticketId, userId, quantity);
    }

    @Override
    public void rollbackPreDeduct(Long ticketId, Long userId, Integer quantity, String requestId) {
        if (requestId == null || requestId.isBlank()) {
            doRollback(ticketId, userId, quantity);
            return;
        }
        String compensatedKey = RedisKeyUtil.orderCompensatedKey(requestId);
        Boolean firstCompensation = stringRedisTemplate.opsForValue().setIfAbsent(compensatedKey, "1", 1, TimeUnit.DAYS);
        if (Boolean.TRUE.equals(firstCompensation)) {
            doRollback(ticketId, userId, quantity);
        }
    }

    private void doRollback(Long ticketId, Long userId, Integer quantity) {
        String stockKey = RedisKeyUtil.ticketStockKey(ticketId);
        String userOrderKey = RedisKeyUtil.ticketOrderUserKey(ticketId);
        stringRedisTemplate.opsForValue().increment(stockKey, quantity.longValue());
        stringRedisTemplate.opsForSet().remove(userOrderKey, String.valueOf(userId));
    }
}




