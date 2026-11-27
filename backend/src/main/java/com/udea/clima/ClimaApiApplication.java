package com.udea.clima;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;

@SpringBootApplication
@EnableCaching
public class ClimaApiApplication {

    public static void main(String[] args) {
        SpringApplication.run(ClimaApiApplication.class, args);
    }
}
