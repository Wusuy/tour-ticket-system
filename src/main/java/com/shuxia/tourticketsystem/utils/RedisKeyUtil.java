package com.shuxia.tourticketsystem.utils;

public final class RedisKeyUtil {

    private static final String TICKET_STOCK_KEY_PREFIX = "ticket:stock:";
    private static final String TICKET_ORDER_USER_KEY_PREFIX = "ticket:order:user:";
    private static final String ORDER_COMPENSATED_KEY_PREFIX = "ticket:order:compensated:";
    private static final String SCENIC_DETAIL_CACHE_KEY_PREFIX = "scenic:detail:";
    private static final String TICKET_DETAIL_CACHE_KEY_PREFIX = "ticket:detail:";
    private static final String TICKET_LIST_SCENIC_CACHE_KEY_PREFIX = "ticket:list:scenic:";

    private RedisKeyUtil() {
    }

    public static String ticketStockKey(Long ticketId) {
        return TICKET_STOCK_KEY_PREFIX + ticketId;
    }

    public static String ticketOrderUserKey(Long ticketId) {
        return TICKET_ORDER_USER_KEY_PREFIX + ticketId;
    }

    public static String orderCompensatedKey(String requestId) {
        return ORDER_COMPENSATED_KEY_PREFIX + requestId;
    }

    public static String scenicDetailCacheKey(Long scenicId) {
        return SCENIC_DETAIL_CACHE_KEY_PREFIX + scenicId;
    }

    public static String ticketDetailCacheKey(Long ticketId) {
        return TICKET_DETAIL_CACHE_KEY_PREFIX + ticketId;
    }

    public static String ticketListByScenicCacheKey(Long scenicId) {
        return TICKET_LIST_SCENIC_CACHE_KEY_PREFIX + scenicId;
    }
}

