package com.insurance.customer.config;

import java.util.List;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import com.insurance.customer.entity.Customer;
import com.insurance.customer.repository.CustomerRepository;

@Configuration
public class SecurityConfig {

	@Bean
	public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {

	    http
	        .csrf(AbstractHttpConfigurer::disable)
	        .cors(Customizer.withDefaults())

	        .authorizeHttpRequests(authorize -> authorize

	            // Allow customer registration
	            .requestMatchers(
	                HttpMethod.POST,
	                "/api/customers"
	            ).permitAll()

	            // Only customers can access their profile
	            .requestMatchers(
	                "/api/customers/me"
	            ).hasRole("CUSTOMER")

              .requestMatchers(
                      HttpMethod.GET,
                      "/api/customers/*"
              ).hasAnyRole("CUSTOMER", "ADMIN", "AGENT")
	            
	            .requestMatchers(
	                    HttpMethod.GET,
	                    "/api/auth/me"
	                ).hasAnyRole("ADMIN", "AGENT")

	            // Deny other requests
	            .anyRequest().denyAll()
	        )

	        // Enable Basic Authentication
	        .httpBasic(Customizer.withDefaults());

	    return http.build();
	}

    @Bean
    public UserDetailsService userDetailsService(
            PasswordEncoder passwordEncoder,
            CustomerRepository customerRepository) {

        // In-memory Admin
        UserDetails admin = User.withUsername("admin")
                .password(passwordEncoder.encode("admin123"))
                .roles("ADMIN")
                .build();

        // In-memory Agent
        UserDetails agent = User.withUsername("agent")
                .password(passwordEncoder.encode("agent123"))
                .roles("AGENT")
                .build();

        InMemoryUserDetailsManager inMemoryUsers =
                new InMemoryUserDetailsManager(admin, agent);

        return username -> {

            // 1. Check in-memory users first
            if (inMemoryUsers.userExists(username)) {
                return inMemoryUsers.loadUserByUsername(username);
            }

            // 2. Otherwise authenticate customer using ID
            Long customerId;

            try {
                customerId = Long.valueOf(username);
            } catch (NumberFormatException e) {
                throw new UsernameNotFoundException(
                        "Invalid username or customer ID");
            }

            Customer customer = customerRepository
                    .findById(customerId)
                    .orElseThrow(() ->
                        new UsernameNotFoundException(
                                "Customer not found"));

            return User.withUsername(
                        customer.getId().toString())
                    .password(customer.getPassword())
                    .roles("CUSTOMER")
                    .build();
        };
    }
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(List.of("http://localhost:5173", "http://127.0.0.1:5173"));
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("*"));
        config.setAllowCredentials(true);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }
}
