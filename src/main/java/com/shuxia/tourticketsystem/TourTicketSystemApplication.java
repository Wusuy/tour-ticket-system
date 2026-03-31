package com.shuxia.tourticketsystem;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan("com.shuxia.tourticketsystem.mapper")
public class TourTicketSystemApplication {

    public static void main(String[] args) {
        SpringApplication.run(TourTicketSystemApplication.class, args);
    }

}
