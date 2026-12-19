package com.ravel.auth;

import com.ravel.common.web.GlobalExceptionHandler;
import com.ravel.common.web.TraceIdFilter;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;

@SpringBootApplication
@Import(GlobalExceptionHandler.class)
@MapperScan("com.ravel.auth.persistence")
public class RavelAuthApplication {
    public static void main(String[] args) {
        SpringApplication.run(RavelAuthApplication.class, args);
    }

    @Bean
    TraceIdFilter traceIdFilter() {
        return new TraceIdFilter();
    }
}
