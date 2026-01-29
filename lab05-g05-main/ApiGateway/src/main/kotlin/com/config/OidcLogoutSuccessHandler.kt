package com.config

import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.beans.factory.annotation.Value
import org.springframework.security.core.Authentication
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken
import org.springframework.security.oauth2.core.oidc.user.OidcUser
import org.springframework.security.web.authentication.logout.LogoutSuccessHandler
import org.springframework.web.util.UriComponentsBuilder
import java.net.URI

class OidcLogoutSuccessHandler : LogoutSuccessHandler {

    @Value("\${spring.security.oauth2.client.provider.keycloak.end-session-uri}")
    private lateinit var endSessionUri: String

    override fun onLogoutSuccess(
        request: HttpServletRequest,
        response: HttpServletResponse,
        authentication: Authentication?
    ) {
        if (authentication is OAuth2AuthenticationToken) {
            val user = authentication.principal as? OidcUser
            val idToken = user?.idToken?.tokenValue

            if (idToken != null) {
                val logoutUrl = UriComponentsBuilder
                    .fromUri(URI.create(endSessionUri))
                    .queryParam("id_token_hint", idToken)
                    .queryParam("post_logout_redirect_uri", "http://localhost:3000")
                    .build()
                    .toUriString()

                response.sendRedirect(logoutUrl)
                return
            }
        }

        // Fallback to simple redirect if no OIDC session
        response.sendRedirect("/")
    }
}
