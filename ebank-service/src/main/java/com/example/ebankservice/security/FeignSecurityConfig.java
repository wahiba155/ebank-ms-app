package com.example.ebankservice.security;

import feign.RequestInterceptor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class FeignSecurityConfig {
    @Bean
    RequestInterceptor serviceTokenInterceptor(ServiceTokenProvider tokens) {
        return template -> template.header("Authorization", "Bearer " + tokens.getToken());
    }
}