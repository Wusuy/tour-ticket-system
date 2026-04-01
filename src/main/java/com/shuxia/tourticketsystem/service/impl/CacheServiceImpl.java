package com.shuxia.tourticketsystem.service.impl;

import com.shuxia.tourticketsystem.service.CacheService;
import com.shuxia.tourticketsystem.utils.RedisKeyUtil;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

@Service
public class CacheServiceImpl implements CacheService {

    private final StringRedisTemplate stringRedisTemplate;

    public CacheServiceImpl(StringRedisTemplate stringRedisTemplate) {
        this.stringRedisTemplate = stringRedisTemplate;
    }

    @Override
    public void invalidateTicketCache(Long ticketId, Long scenicId) {
        stringRedisTemplate.delete(RedisKeyUtil.ticketDetailCacheKey(ticketId));
        if (scenicId != null) {
            stringRedisTemplate.delete(RedisKeyUtil.ticketListByScenicCacheKey(scenicId));
        }
    }

    @Override
    public void invalidateScenicCache(Long scenicId) {
        stringRedisTemplate.delete(RedisKeyUtil.scenicDetailCacheKey(scenicId));
        stringRedisTemplate.delete(RedisKeyUtil.ticketListByScenicCacheKey(scenicId));
    }
}

