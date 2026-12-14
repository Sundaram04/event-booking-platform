package com.eventbooking.event_booking_platform.config;

import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import com.eventbooking.event_booking_platform.model.Role;
import com.eventbooking.event_booking_platform.model.User;
import com.eventbooking.event_booking_platform.repository.UserRepository;

@Configuration
@Profile("demo-accounts")
public class DemoAccounts {
    @Bean
    ApplicationRunner seedDemoAccounts(UserRepository users, PasswordEncoder passwords) {
        return args -> {
            seed(users, passwords, Role.USER, "Demo Attendee", "attendee@eventline.example", "EventlineAttendee!27");
            seed(users, passwords, Role.ORGANIZER, "Demo Organizer", "organizer@eventline.example", "EventlineOrganizer!27");
            seed(users, passwords, Role.ADMIN, "Demo Admin", "admin@eventline.example", "EventlineAdmin!27");
        };
    }

    private static void seed(UserRepository users, PasswordEncoder passwords, Role role,
            String name, String email, String password) {
        if (!users.existsByEmailIgnoreCase(email)) {
            users.save(new User(null, name, email, passwords.encode(password), role));
        }
    }
}
