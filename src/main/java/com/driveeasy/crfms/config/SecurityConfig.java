package com.driveeasy.crfms.config;

import com.driveeasy.crfms.service.CustomUserDetailsService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {

    private final CustomUserDetailsService userDetailsService;

    public SecurityConfig(CustomUserDetailsService userDetailsService) {
        this.userDetailsService = userDetailsService;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationManager authenticationManager(
            AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http)
            throws Exception {

        http
            .userDetailsService(userDetailsService)
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(
                    "/",
                    "/search",
                    "/vehicles/public/**",
                    "/login",
                    "/register",
                    "/css/**",
                    "/js/**",
                    "/images/**",
                    "/error"
                ).permitAll()
                .requestMatchers("/staff/**").hasAnyRole("BRANCH_STAFF", "ADMIN")
                .requestMatchers("/branches/**").hasRole("ADMIN")
                .requestMatchers("/vehicles/**").hasAnyRole("FLEET_MANAGER", "ADMIN")
                .requestMatchers("/fleet/**").hasAnyRole("FLEET_MANAGER", "ADMIN")
                .requestMatchers("/admin/**").hasRole("ADMIN")
                .requestMatchers("/driver/**").hasAnyRole("DRIVER", "ADMIN")
                .requestMatchers("/bookings/**").hasRole("CUSTOMER")
                .requestMatchers("/customer/**").hasRole("CUSTOMER")
                .requestMatchers("/complaints/manage/**").hasAnyRole("BRANCH_STAFF", "ADMIN")
                .requestMatchers("/complaints/**").hasRole("CUSTOMER")
                .requestMatchers("/invoices/**").authenticated()
                .requestMatchers("/files/**").authenticated()
                .requestMatchers("/notifications/**").authenticated()
                .anyRequest().authenticated()
            )
            .formLogin(form -> form
                .loginPage("/login")
                .defaultSuccessUrl("/dashboard", true)
                .permitAll()
            )
            .logout(logout -> logout
                .logoutSuccessUrl("/login?logout")
                .permitAll()
            );

        return http.build();
    }
}
