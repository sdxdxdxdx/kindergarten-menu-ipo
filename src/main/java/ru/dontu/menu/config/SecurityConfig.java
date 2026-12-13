package ru.dontu.menu.config;

import jakarta.servlet.DispatcherType;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {
    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    UserDetailsService users(@Value("${menu.planner-password}") String planner,
                             @Value("${menu.kitchen-password}") String kitchen, PasswordEncoder encoder) {
        return new InMemoryUserDetailsManager(
                User.withUsername("planner").password(encoder.encode(planner)).roles("PLANNER").build(),
                User.withUsername("kitchen").password(encoder.encode(kitchen)).roles("KITCHEN").build());
    }

    @Bean
    SecurityFilterChain web(HttpSecurity http) throws Exception {
        return http
                .authorizeHttpRequests(auth -> auth
                        .dispatcherTypeMatchers(DispatcherType.ERROR, DispatcherType.FORWARD).permitAll()
                        .requestMatchers("/login", "/styles.css").permitAll()
                        .requestMatchers(HttpMethod.GET, "/menus/new", "/menus/*/edit").hasRole("PLANNER")
                        .requestMatchers(HttpMethod.POST, "/menus", "/menus/**").hasRole("PLANNER")
                        .anyRequest().authenticated())
                .formLogin(login -> login.loginPage("/login").defaultSuccessUrl("/menus").permitAll())
                .logout(logout -> logout.logoutSuccessUrl("/login?logout"))
                .build();
    }
}
