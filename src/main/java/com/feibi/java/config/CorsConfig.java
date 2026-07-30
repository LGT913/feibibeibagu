package com.feibi.java.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * 全局跨域配置
 * 本项目前后端不分离（Thymeleaf），正常同源无跨域问题。
 * 此配置用于兼容反向代理或调试场景下载。
 * 
 * 安全说明：禁止 allowCredentials(true) 与 allowedOriginPatterns("*") 同时使用，
 * 否则任何第三方网站均可带凭据跨域请求本系统，完全绕过 CSRF 保护。
 */
@Configuration
public class CorsConfig implements WebMvcConfigurer {

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/**")
                // 生产环境必须改为具体域名，禁止使用通配符
                .allowedOriginPatterns("http://localhost:*", "http://127.0.0.1:*")
                .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
                .allowedHeaders("*")
                .allowCredentials(true)
                .maxAge(3600);
    }
}
