package com.shuxia.tourticketsystem.utils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.ThreadLocalRandom;

public final class OrderNoGenerator {

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS");

    private OrderNoGenerator() {
    }

    public static String generate() {
        int random = ThreadLocalRandom.current().nextInt(1000, 9999);
        return "ORD" + LocalDateTime.now().format(FORMATTER) + random;
    }
}

