package com.campusiq.config;

import com.campusiq.service.UserService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class DataInitializer {

    @Bean
    public CommandLineRunner defaultAdmin(UserService userService) {
        return args -> userService.createAdminIfMissing(
            "CampusIQ Admin",
            "admin@campusiq.local",
            "Admin@12345",
            "Administration"
        );
    }
}
