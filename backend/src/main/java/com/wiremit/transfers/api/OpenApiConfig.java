package com.wiremit.transfers.api;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;

@Configuration
public class OpenApiConfig {

	@Bean
	public OpenAPI transfersOpenApi() {
		return new OpenAPI().info(new Info()
				.title("Wiremit transfers")
				.version("0.0.1")
				.description("""
						Customers send USD to a saved recipient. The fee is 3% with a minimum of USD 2.00.
						Sample customers: 1 Tariro Moyo, 2 Blessing Ncube, 3 Chiedza Dube.
						Tariro's recipients are 1 Amina Hassan and 2 John Banda. Recipient 3 belongs to Blessing.
						Amounts must be from 10.00 to 1000.00.
						"""));
	}

}
