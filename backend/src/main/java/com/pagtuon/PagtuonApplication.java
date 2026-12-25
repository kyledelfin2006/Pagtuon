package com.pagtuon;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class PagtuonApplication {

    public static void main(String[] args) {
        SpringApplication.run(PagtuonApplication.class, args);
    }
}
