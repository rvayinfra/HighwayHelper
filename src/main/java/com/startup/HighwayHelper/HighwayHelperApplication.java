package com.startup.HighwayHelper;

import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;

@SpringBootApplication
public class HighwayHelperApplication {

	public static void main(String[] args) {
		SpringApplication.run(HighwayHelperApplication.class, args);
	}
	
	@Bean
	GroupedOpenApi publicAPI() {
		
		return GroupedOpenApi.builder().group("public-apis").pathsToMatch("/**").build();
		
	}
	
	@Bean
	OpenAPI customOpenAPI() {
		
		return new OpenAPI()
				.info(new Info().title("Highway Helper").version("0.0.1"))
				.addSecurityItem(new SecurityRequirement().addList("bearerAuth"))
				.components(
						new Components()
						.addSecuritySchemes("bearerAuth", new SecurityScheme()
								.type(SecurityScheme.Type.HTTP)
								.scheme("berer")
								.bearerFormat("JWT")));
	}

}
