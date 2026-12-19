package com.salesmanager.shop.application.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;

import java.util.List;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * OpenAPI (Swagger) configuration.
 *
 * Serves the API documentation via springdoc-openapi.
 * http://localhost:8080/swagger-ui/index.html  http://localhost:8080/v3/api-docs
 */
@Configuration
public class DocumentationConfiguration {

	public static final Contact DEFAULT_CONTACT = new Contact()
			.name("Shopizer").url("https://www.shopizer.com");

	private static final String HOST = "localhost:8080";

	@Bean
	public OpenAPI api() {
		Info info = new Info()
				.title("Shopizer REST API")
				.description("API for Shopizer e-commerce. Contains public end points as well as private end points requiring basic authentication and remote authentication based on jwt bearer token. URL patterns containing /private/** use bearer token; those are authorized customer and administrators administration actions.")
				.version("1.0")
				.contact(DEFAULT_CONTACT)
				.license(new License().name("Apache 2.0").url("http://www.apache.org/licenses/LICENSE-2.0"));

		SecurityScheme jwt = new SecurityScheme()
				.type(SecurityScheme.Type.HTTP)
				.scheme("bearer")
				.bearerFormat("JWT")
				.in(SecurityScheme.In.HEADER);

		SecurityRequirement requirement = new SecurityRequirement().addList("JWT");

		return new OpenAPI()
				.info(info)
				.servers(List.of(new Server().url(HOST)))
				.components(new Components().addSecuritySchemes("JWT", jwt))
				.addSecurityItem(requirement);
	}

}
