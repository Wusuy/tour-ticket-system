package com.shuxia.tourticketsystem.service;

public interface CacheService {

    void invalidateTicketCache(Long ticketId, Long scenicId);

    void invalidateScenicCache(Long scenicId);
}

