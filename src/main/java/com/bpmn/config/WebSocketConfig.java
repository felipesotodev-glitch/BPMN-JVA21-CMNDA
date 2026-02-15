package com.bpmn.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

@Configuration
@EnableWebSocketMessageBroker
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    @Value("${app.cors.allowed-origins:http://localhost:4200}")
    private String allowedOrigins;

    @Override
    public void configureMessageBroker(MessageBrokerRegistry config) {
        config.enableSimpleBroker("/topic");
        config.setApplicationDestinationPrefixes("/app");
    }

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        String[] origins = allowedOrigins.split(",");
        // Separar origenes exactos de patrones con wildcard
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

        var endpoint = registry.addEndpoint("/ws");
        if (!exact.isEmpty()) {
            endpoint.setAllowedOrigins(exact.toArray(new String[0]));
        }
        if (!patterns.isEmpty()) {
            endpoint.setAllowedOriginPatterns(patterns.toArray(new String[0]));
        }
        endpoint.withSockJS();
    }
}
