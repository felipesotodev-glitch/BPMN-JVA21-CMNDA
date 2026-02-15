package com.bpmn.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class CorsConfig {

    @Value("${app.cors.allowed-origins:http://localhost:4200}")
    private String allowedOrigins;

    @Bean
    public WebMvcConfigurer corsConfigurer() {
        return new WebMvcConfigurer() {
            @Override
            public void addCorsMappings(CorsRegistry registry) {
                String[] origins = allowedOrigins.split(",");
                // Separar origenes exactos de patrones con wildcard (*)
                java.util.List<String> exact = new java.util.ArrayList<>();
                java.util.List<String> patterns = new java.util.ArrayList<>();
                for (String origin : origins) {
                    String trimmed = origin.trim();
                    if (trimmed.contains("*")) {
                        patterns.add(trimmed);
                    } else {
                        exact.add(trimmed);
                    }
                }

                var apiMapping = registry.addMapping("/api/**")
                        .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
                        .allowedHeaders("*")
                        .allowCredentials(true)
                        .maxAge(3600);

                var wsMapping = registry.addMapping("/ws/**")
                        .allowedMethods("GET", "POST", "OPTIONS")
                        .allowedHeaders("*")
                        .allowCredentials(true);

                if (!exact.isEmpty()) {
                    apiMapping.allowedOrigins(exact.toArray(new String[0]));
                    wsMapping.allowedOrigins(exact.toArray(new String[0]));
                }
                if (!patterns.isEmpty()) {
                    apiMapping.allowedOriginPatterns(patterns.toArray(new String[0]));
                    wsMapping.allowedOriginPatterns(patterns.toArray(new String[0]));
                }
            }
        };
    }
}
