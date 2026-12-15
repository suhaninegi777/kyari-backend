package com.example.kyari_backend.config;
import com.example.kyari_backend.entity.User;
import com.example.kyari_backend.enums.Role;
import com.example.kyari_backend.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class DataSeeder {
    @Bean
    CommandLineRunner seedUsers(UserRepository userRepo, PasswordEncoder encoder) {
        return args -> {
            if (!userRepo.existsByEmail("admin@kyari.in")) {
                User admin = new User();
                admin.setFullName("Kyari Admin");
                admin.setEmail("admin@kyari.in");
                admin.setMobileNumber("9999999999");
                admin.setPasswordHash(encoder.encode("admin123"));
                admin.setRole(Role.ADMIN);
                userRepo.save(admin);
            }
            if (!userRepo.existsByEmail("delivery@kyari.in")) {
                User boy = new User();
                boy.setFullName("Ramesh Delivery");
                boy.setEmail("delivery@kyari.in");
                boy.setMobileNumber("9888888888");
                boy.setPasswordHash(encoder.encode("delivery123"));
                boy.setRole(Role.DELIVERY_BOY);
                userRepo.save(boy);
            }
        };
    }
}