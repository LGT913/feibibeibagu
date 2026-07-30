package com.feibi.java.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Web MVC 配置
 * 将上传文件存储目录映射为静态资源访问路径，实现上传文件与代码隔离
 */
@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    @Value("${feibi.upload-path}")
    private String uploadPath;

    /**
     * 上传文件访问路径映射：
     * 浏览器访问 /uploads/** 时，从配置的上传目录读取文件
     */
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        // 路径结尾必须是分隔符
        String location = uploadPath.endsWith("/") ? uploadPath : uploadPath + "/";
        // file: 协议需要以 / 结尾
        registry.addResourceHandler("/uploads/**")
                .addResourceLocations("file:" + location);
    }
}
