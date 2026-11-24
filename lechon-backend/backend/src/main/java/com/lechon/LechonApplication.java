package com.lechon;

import com.lechon.config.AppProps;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
@EnableConfigurationProperties(AppProps.class)
public class LechonApplication {
    public static void main(String[] args) {
        SpringApplication.run(LechonApplication.class, args);
    }
}
