package gr.dit.hua.courier.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Defines the Courier Service OpenAPI metadata, authentication scheme,
 * and the endpoints included in the courier-api documentation group.
 */
@Configuration
public class OpenApiConfig {

        /**
         * Describes the API and declares HTTP Basic authentication
         * as the security scheme used by its endpoints.
         *
         * @return OpenAPI definition displayed by Swagger UI
         */
        @Bean
        public OpenAPI openAPI() {
                return new OpenAPI()
                        .info(new Info()
                                .title("Courier Service API")
                                .version("v1")
                                .description(
                                        "API for creating and tracking deliveries.")
                        )
                        .components(new Components()
                                .addSecuritySchemes("BasicAuth", new SecurityScheme()
                                        .type(SecurityScheme.Type.HTTP)
                                        .scheme("basic")
                                )
                        )
                        .addSecurityItem(new SecurityRequirement().addList("BasicAuth"));
        }

        /**
         * Creates a Swagger documentation group containing the Courier
         * delivery endpoints.
         *
         * @return OpenAPI group for the delivery REST API
         */
        @Bean
        public GroupedOpenApi groupedOpenApi() {
                return GroupedOpenApi.builder()
                        .group("courier-api")
                        .packagesToScan("gr.dit.hua.courier.web.ui")
                        .pathsToMatch("/api/v1/deliveries/**")
                        .build();
        }
}