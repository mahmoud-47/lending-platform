package com.lendingplatform.product.config;

import java.util.Optional;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.domain.AuditorAware;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

@Configuration
@EnableJpaAuditing(auditorAwareRef = "auditorProvider")
public class JpaAuditingConfig {

    /**
     * The caller's identity arrives as the X-User-Id header, forwarded by the API Gateway
     * after it validates the JWT. Falls back to "system" for requests with no such header
     * (background jobs, tests, or direct calls made outside the gateway).
     */
    @Bean
    public AuditorAware<String> auditorProvider() {
        return () -> {
            ServletRequestAttributes attributes =
                    (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            if (attributes == null) {
                return Optional.of("system");
            }
            String userId = attributes.getRequest().getHeader("X-User-Id");
            return Optional.of(userId != null ? userId : "system");
        };
    }
}
