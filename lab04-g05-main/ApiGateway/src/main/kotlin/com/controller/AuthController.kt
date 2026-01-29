package com.controller

import org.springframework.security.core.Authentication
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient
import org.springframework.security.oauth2.client.annotation.RegisteredOAuth2AuthorizedClient
import org.springframework.security.oauth2.core.oidc.user.OidcUser
import org.springframework.security.web.csrf.CsrfToken
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/auth")
class AuthController {

    @GetMapping("/userinfo")
    fun getUserInfo(
        @AuthenticationPrincipal oidcUser: OidcUser?,
        @RegisteredOAuth2AuthorizedClient("keycloak") authorizedClient: OAuth2AuthorizedClient?
    ): Map<String, Any?> {
        try {
            if (oidcUser == null) {
                return mapOf("authenticated" to false)
            }

            // Get the access token (JWT)
            val accessToken = authorizedClient?.accessToken?.tokenValue
            
            // Extract realm roles from Access Token (JWT)
            // The ID Token (OidcUser) might not have realm_access, but the Access Token usually does
            var roles: List<String> = emptyList()
            
            if (accessToken != null) {
                try {
                    val jwt = com.nimbusds.jwt.JWTParser.parse(accessToken)
                    val claims = jwt.jwtClaimsSet.claims
                    val realmAccess = claims["realm_access"] as? Map<*, *>
                    if (realmAccess != null) {
                        roles = (realmAccess["roles"] as? List<*>)?.map { it.toString() } ?: emptyList()
                    }
                } catch (e: Exception) {
                    // Fallback or log error
                    e.printStackTrace()
                }
            }
            
            // Fallback to OidcUser authorities if roles are still empty
            if (roles.isEmpty()) {
                 val realmAccess = oidcUser.getClaimAsMap("realm_access")
                 roles = (realmAccess?.get("roles") as? List<*>)?.map { it.toString() }
                    ?: oidcUser.authorities.map { it.authority }
            }

            return mapOf(
                "authenticated" to true,
                "userId" to oidcUser.subject,
                "username" to oidcUser.preferredUsername,
                "name" to oidcUser.fullName,
                "email" to oidcUser.email,
                "roles" to roles,
                "accessToken" to accessToken
            )
        } catch (e: Exception) {
            e.printStackTrace()
            return mapOf("authenticated" to false, "error" to e.message)
        }
    }

    @GetMapping("/status")
    fun getAuthStatus(authentication: Authentication?): Map<String, Any> {
        return mapOf(
            "authenticated" to (authentication != null && authentication.isAuthenticated),
            "principal" to (authentication?.name ?: "anonymous")
        )
    }

    @GetMapping("/csrf")
    fun getCsrfToken(csrfToken: CsrfToken): Map<String, String> {
        return mapOf(
            "token" to csrfToken.token,
            "headerName" to csrfToken.headerName,
            "parameterName" to csrfToken.parameterName
        )
    }
}
