package com.sanatan.paysa.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI paysaOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("PAYSA — Payment Orchestration & Wallet API")
                        .version("1.0.0")
                        .description("Simulated Indian payment orchestration, wallet, refund, and double-entry ledger platform in INR.")
                        .contact(new Contact()
                                .name("Sanatan Sharma")
                                .email("work.sanatan18@gmail.com")
                                .url("https://github.com/sanatan0x9")));
    }
}
