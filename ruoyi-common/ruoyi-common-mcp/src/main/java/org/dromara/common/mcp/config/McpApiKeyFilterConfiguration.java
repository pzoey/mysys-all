package org.dromara.common.mcp.config;

import jakarta.servlet.Filter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.util.Collections;
import java.util.Locale;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/**
 * MCP 公网入口 API Key 校验，与普通 Web 登录拦截器独立。
 * 仅校验调用方应用，不代表最终员工身份或业务权限。
 */
@Configuration(proxyBeanMethods = false)
public class McpApiKeyFilterConfiguration {

    private static final Logger log = LoggerFactory.getLogger(McpApiKeyFilterConfiguration.class);

    @Bean
    @ConditionalOnProperty(prefix = "spring.ai.mcp.server", name = "enabled", havingValue = "true")
    public FilterRegistrationBean<Filter> mcpApiKeyFilter(
        @Value("${MCP_API_KEY:}") String configuredKey) {
        Filter filter = (request, response, chain) -> {
            HttpServletRequest httpRequest = (HttpServletRequest) request;
            HttpServletResponse httpResponse = (HttpServletResponse) response;
            if (configuredKey.isBlank()) {
                httpResponse.sendError(HttpServletResponse.SC_SERVICE_UNAVAILABLE, "MCP authentication is not configured");
                return;
            }
            String providedKey = httpRequest.getHeader("X-API-Key");
            if (providedKey == null || !MessageDigest.isEqual(
                configuredKey.getBytes(StandardCharsets.UTF_8),
                providedKey.getBytes(StandardCharsets.UTF_8))) {
                httpResponse.setHeader("WWW-Authenticate", "ApiKey");
                httpResponse.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Invalid MCP API key");
                return;
            }
            if (Boolean.parseBoolean(System.getenv().getOrDefault("MCP_DEBUG_REQUEST", "false"))) {
                Collections.list(httpRequest.getHeaderNames()).forEach(name -> {
                    String lower = name.toLowerCase(Locale.ROOT);
                    if (lower.equals("authorization") || lower.equals("x-api-key") ||
                        lower.equals("cookie") || lower.equals("mcp-session-id") ||
                        lower.contains("token") || lower.contains("secret") || lower.contains("key")) {
                        log.info("MCP request header {}=[REDACTED]", name);
                    } else {
                        log.info("MCP request header {}={}", name, httpRequest.getHeader(name));
                    }
                });
                log.info("MCP request method={}, uri={}", httpRequest.getMethod(), httpRequest.getRequestURI());
            }
            chain.doFilter(request, response);
        };
        FilterRegistrationBean<Filter> registration = new FilterRegistrationBean<>(filter);
        registration.setName("mcpApiKeyFilter");
        registration.addUrlPatterns("/mcp", "/mcp/*");
        registration.setOrder(-100);
        return registration;
    }
}
