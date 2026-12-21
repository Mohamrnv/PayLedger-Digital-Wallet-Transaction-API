package com.payledger.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI payLedgerOpenApi() {
        Info info = new Info()
                .title("PayLedger API")
                .version("v1")
                .description("Digital Wallet & Double-Entry Ledger API");

        return new OpenAPI().info(info);
    }
}
