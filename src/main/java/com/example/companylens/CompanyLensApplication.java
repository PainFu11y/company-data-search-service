package com.example.companylens;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class CompanyLensApplication {

    public static void main(String[] args) {
        SpringApplication.run(CompanyLensApplication.class, args);
    }

}
