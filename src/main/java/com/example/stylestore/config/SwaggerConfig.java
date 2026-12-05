package com.example.stylestore.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class SwaggerConfig {

    @Bean
    public OpenAPI styleStoreOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("StyleStore Fashion E-Commerce REST API")
                        .description("RESTful API documentation for StyleStore — apparel catalog, variants, shopping cart, orders, and fulfillment.")
                        .version("v1.0.0")
                        .contact(new Contact()
                                .name("StyleStore Team")
                                .url("https://github.com/gokulkamalesh8-blip/StyleStore"))
                        .license(new License()
                                .name("Apache 2.0")
                                .url("https://www.apache.org/licenses/LICENSE-2.0")));
    }
}
