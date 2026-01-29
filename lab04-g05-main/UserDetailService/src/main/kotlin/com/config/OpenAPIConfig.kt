package com.config

import io.swagger.v3.oas.models.Components
import io.swagger.v3.oas.models.OpenAPI
import io.swagger.v3.oas.models.info.Info
import io.swagger.v3.oas.models.security.SecurityRequirement
import io.swagger.v3.oas.models.security.SecurityScheme
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

@Configuration
class OpenAPIConfig {

    @Bean
    fun customOpenAPI(): OpenAPI {
        val securitySchemeName = "bearerAuth"
        
        return OpenAPI()
            .info(
                Info()
                    .title("User Detail Service API")
                    .version("1.0")
                    .description(
                        """
                        User management microservice with OAuth2/OIDC authentication.
                        
                        **Authentication Required:**
                        All endpoints require a valid JWT Bearer token from Keycloak.
                        
                        **How to authenticate:**
                        1. Login through the API Gateway at http://localhost:8080/oauth2/authorization/keycloak
                        2. Copy your access token from the Gateway's user info endpoint: http://localhost:8080/api/auth/userinfo
                        3. Click 'Authorize' button above and paste the token
                        4. The token will be included in all requests
                        
                        **Roles:**
                        - **admin**: Full access to all user management operations
                        - **manager**: Can list and view users
                        - **staff**: Can list and view users
                        """.trimIndent()
                    )
            )
            .components(
                Components()
                    .addSecuritySchemes(
                        securitySchemeName,
                        SecurityScheme()
                            .type(SecurityScheme.Type.HTTP)
                            .scheme("bearer")
                            .bearerFormat("JWT")
                            .description("JWT token obtained from Keycloak via API Gateway")
                    )
            )
            .addSecurityItem(SecurityRequirement().addList(securitySchemeName))
    }
}
