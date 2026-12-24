package com.example.stockflow.security;

import com.example.stockflow.dto.ApiResponse;
import jakarta.servlet.DispatcherType;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.servlet.HandlerExceptionResolver;
import tools.jackson.databind.json.JsonMapper;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http, JwtTokenProvider jwtTokenProvider,
            UserDetailsService users, JsonMapper json,
            @Qualifier("handlerExceptionResolver") HandlerExceptionResolver resolver) throws Exception {
        String[] catalog = {"/api/v1/products/**", "/api/v1/categories/**"};
        String[] warehouses = {"/api/v1/warehouses/**"};
        String[] transactions = {"/api/v1/transactions/**"};

        http.csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(errors -> errors
                        .authenticationEntryPoint((request, response, ex) -> {
                            response.setHeader(HttpHeaders.WWW_AUTHENTICATE, "Bearer");
                            response.setStatus(401);
                            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                            json.writeValue(response.getOutputStream(), ApiResponse.body(401, "Authentication required", null));
                        })
                        .accessDeniedHandler((request, response, ex) -> {
                            response.setStatus(403);
                            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                            json.writeValue(response.getOutputStream(), ApiResponse.body(403, "Access denied", null));
                        }))
                .authorizeHttpRequests(auth -> auth
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .requestMatchers("/", "/index.html", "/static/**", "/css/**", "/js/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/auth/register", "/api/v1/auth/login").permitAll()
                        .requestMatchers(HttpMethod.GET, catalog).hasAnyRole("ADMIN", "WAREHOUSE_STAFF", "SALES_STAFF", "USER")
                        .requestMatchers(HttpMethod.GET, warehouses).hasAnyRole("ADMIN", "WAREHOUSE_STAFF", "SALES_STAFF")
                        .requestMatchers("/api/v1/users/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.DELETE, "/api/v1/suppliers/**").hasRole("ADMIN")
                        .requestMatchers("/api/v1/suppliers/**", "/api/v1/stock-in/**").hasAnyRole("ADMIN", "WAREHOUSE_STAFF")
                        .requestMatchers("/api/v1/stock-out/**", "/api/v1/inventory/**", "/api/v1/dashboard/**")
                                .hasAnyRole("ADMIN", "WAREHOUSE_STAFF", "SALES_STAFF")
                        .requestMatchers(HttpMethod.DELETE, catalog).hasRole("ADMIN")
                        .requestMatchers(HttpMethod.DELETE, warehouses).hasRole("ADMIN")
                        .requestMatchers(catalog).hasAnyRole("ADMIN", "WAREHOUSE_STAFF")
                        .requestMatchers(warehouses).hasAnyRole("ADMIN", "WAREHOUSE_STAFF")
                        .requestMatchers(transactions).hasAnyRole("ADMIN", "WAREHOUSE_STAFF", "SALES_STAFF")
                        .anyRequest().denyAll())
                .addFilterBefore(new JwtAuthenticationFilter(jwtTokenProvider, users, resolver),
                        UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    AuthenticationManager authenticationManager(UserDetailsService users, PasswordEncoder encoder) {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider(users);
        provider.setPasswordEncoder(encoder);
        return new ProviderManager(provider);
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
