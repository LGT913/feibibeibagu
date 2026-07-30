package com.feibi.java;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 菲比学Java 启动类
 */
@SpringBootApplication
@MapperScan("com.feibi.java.mapper")
public class FeibiJavaApplication {

    public static void main(String[] args) {
        SpringApplication.run(FeibiJavaApplication.class, args);
    }
}
