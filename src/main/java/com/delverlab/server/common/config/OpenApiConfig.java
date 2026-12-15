package com.delverlab.server.common.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

	@Bean
	OpenAPI delverLabOpenApi() {
		return new OpenAPI()
				.info(new Info()
						.title("DelverLab API")
						.version("v1")
						.description("Central experiment definitions and coordination API for DelverLab."));
	}

}
