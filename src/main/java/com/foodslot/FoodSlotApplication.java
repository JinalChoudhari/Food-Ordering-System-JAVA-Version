package com.foodslot;

import java.util.TimeZone;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * FoodSlot - Location and Time-Slot Based Food Ordering System.
 * Java / Spring Boot migration of the original PHP application.
 */
@SpringBootApplication
@EnableScheduling
public class FoodSlotApplication {

    public static void main(String[] args) {
        // Business time zone must match the MySQL server time zone (see README).
        String tz = System.getenv().getOrDefault("APP_TIMEZONE", "Asia/Kolkata");
        TimeZone.setDefault(TimeZone.getTimeZone(tz));
        SpringApplication.run(FoodSlotApplication.class, args);
    }
}
