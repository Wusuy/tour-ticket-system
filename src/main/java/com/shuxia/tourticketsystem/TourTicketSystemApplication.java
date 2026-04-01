package com.shuxia.tourticketsystem;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.kafka.annotation.EnableKafka;

@SpringBootApplication
@MapperScan("com.shuxia.tourticketsystem.mapper")
@EnableKafka
public class TourTicketSystemApplication {

    public static void main(String[] args) {
        SpringApplication.run(TourTicketSystemApplication.class, args);
    }

}
