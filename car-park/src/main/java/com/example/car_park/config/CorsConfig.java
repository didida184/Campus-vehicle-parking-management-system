package com.example.car_park.config; // 推荐放在 config 包下

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * 全局 CORS 配置类
 */
@Configuration // 标记这是一个配置类
public class CorsConfig implements WebMvcConfigurer {

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        // 为所有接口（/**）配置 CORS 规则
        registry.addMapping("/**")
                .allowedOriginPatterns("*")
                // 允许这些 HTTP 请求方法
                .allowedMethods("POST", "GET", "PUT", "DELETE", "OPTIONS")
                .allowedHeaders("*") // 允许所有请求头
                // 允许携带 Cookie 等认证信息（如果需要的话）
                .allowCredentials(true)
                // 设置预检请求（OPTIONS）的有效期，单位秒，避免频繁发送预检请求
                .maxAge(3600);
    }
}