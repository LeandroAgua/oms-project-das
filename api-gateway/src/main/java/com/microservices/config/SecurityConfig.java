package com.microservices.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.web.server.SecurityWebFilterChain;

@Configuration
@EnableWebFluxSecurity
public class SecurityConfig {

    private static final Logger log = LoggerFactory.getLogger(SecurityConfig.class);

    // Course fork: lets the lab run the gateway without Keycloak at first.
    // Default true = original behaviour. Turn off with --oms.security.enabled=false
    // (or the environment variable OMS_SECURITY_ENABLED=false).
    @Value("${oms.security.enabled:true}")
    private boolean securityEnabled;

    @Bean
    public SecurityWebFilterChain springSecurityFilterChain(ServerHttpSecurity serverHttpSecurity) {
        if (!securityEnabled) {
            log.warn("Gateway security is DISABLED (oms.security.enabled=false): every request is let through without a token.");
            serverHttpSecurity
                    .csrf().disable()
                    .authorizeExchange(exchange -> exchange.anyExchange().permitAll());
            return serverHttpSecurity.build();
        }
        serverHttpSecurity
                .csrf().disable()
                .authorizeExchange(exchange ->
                        exchange.pathMatchers("/eureka/**")
                                .permitAll()
                                .anyExchange()
                                .authenticated())
                .oauth2ResourceServer(ServerHttpSecurity.OAuth2ResourceServerSpec::jwt);
        return serverHttpSecurity.build();
    }
}
