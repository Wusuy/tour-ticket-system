package com.shuxia.tourticketsystem.utils;

public final class RedisKeyUtil {

    private static final String TICKET_STOCK_KEY_PREFIX = "ticket:stock:";
    private static final String TICKET_ORDER_USER_KEY_PREFIX = "ticket:order:user:";
    private static final String ORDER_COMPENSATED_KEY_PREFIX = "ticket:order:compensated:";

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
}

