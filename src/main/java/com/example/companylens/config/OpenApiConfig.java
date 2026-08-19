package com.example.companylens.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI companyLensOpenApi() {
        return new OpenAPI().info(new Info()
                .title("company-lens API")
                .description("Search UK companies via Companies House.")
                .version("v1"));
    }
}
