package com.lendingplatform.loan.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI loanServiceOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Loan Service API")
                        .description("Core loan engine: disbursement, repayment, fees, sweep jobs")
                        .version("v1"));
    }
}
