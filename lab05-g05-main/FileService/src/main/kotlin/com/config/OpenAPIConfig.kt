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
                    .title("File Service API")
                    .version("1.0")
                    .description(
                        """
                        File Management Service with OAuth2/OIDC Authentication
                        
                        **How to authenticate:**
                        1. Login at the Gateway: http://localhost:8080
                        2. Get your access token from browser console:
                           ```
                           fetch('/api/auth/token-debug')
                             .then(r => r.json())
                             .then(d => {
                               console.log('Token:', d.accessToken);
                               console.log('User ID:', JSON.parse(atob(d.accessToken.split('.')[1])).sub);
                             })
                           ```
                        3. Click "Authorize" button below
                        4. Enter: `Bearer <your-token>`
                        5. Click "Authorize"
                        
                        **Required Roles:**
                        - Most endpoints require: `staff`, `manager`, or `admin` role
                        - Delete operations: `admin` role only (or file owner)
                        - Share management: `manager` or `admin` role (or file owner)
                        
                        **Finding Your User ID:**
                        - It's the `sub` claim in your JWT token (shown in console command above)
                        - Or check: http://localhost:8080 (displayed after login)
                        """.trimIndent()
                    )
            )
            .addSecurityItem(SecurityRequirement().addList(securitySchemeName))
            .components(
                Components()
                    .addSecuritySchemes(
                        securitySchemeName,
                        SecurityScheme()
                            .name(securitySchemeName)
                            .type(SecurityScheme.Type.HTTP)
                            .scheme("bearer")
                            .bearerFormat("JWT")
                            .description("JWT token from Keycloak. Get it from: http://localhost:8080/api/auth/token-debug")
                    )
            )
    }
}
