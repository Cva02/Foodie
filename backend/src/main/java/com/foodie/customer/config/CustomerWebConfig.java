package com.foodie.customer.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class CustomerWebConfig implements WebMvcConfigurer {
    private final CustomerAuthInterceptor auth;

    public CustomerWebConfig(CustomerAuthInterceptor auth) {
        this.auth = auth;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(auth)
                .addPathPatterns(
                        "/api/customer/**",
                        "/api/users/**",
                        "/api/notifications/**",
                        "/api/restaurants/**"
                );
    }
}
