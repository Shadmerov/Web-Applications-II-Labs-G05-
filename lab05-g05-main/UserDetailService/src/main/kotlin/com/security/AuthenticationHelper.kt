package com.security

import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.stereotype.Component
import java.util.UUID

/**
 * Helper class to extract user information from JWT token in SecurityContext
 */
@Component
class AuthenticationHelper {

    /**
     * Get the username from the current JWT token
     */
    fun getCurrentUsername(): String {
        val jwt = getJwt()
        return jwt.getClaimAsString("preferred_username") ?: "anonymous"
    }

    /**
     * Get the user ID (UUID) from the JWT token's 'sub' claim
     */
    fun getCurrentUserId(): UUID {
        val jwt = getJwt()
        val sub = jwt.getClaimAsString("sub") ?: throw IllegalStateException("No sub claim in JWT")
        return UUID.fromString(sub)
    }

    /**
     * Get all realm roles from the JWT token
     */
    fun getCurrentUserRoles(): List<String> {
        val jwt = getJwt()
        val realmAccess = jwt.getClaimAsMap("realm_access") ?: return emptyList()
        @Suppress("UNCHECKED_CAST")
        return (realmAccess["roles"] as? List<String>) ?: emptyList()
    }

    /**
     * Check if current user has a specific role
     */
    fun hasRole(role: String): Boolean {
        return getCurrentUserRoles().contains(role)
    }

    /**
     * Check if current user is an admin
     */
    fun isAdmin(): Boolean = hasRole("admin")

    /**
     * Check if current user is a manager
     */
    fun isManager(): Boolean = hasRole("manager")

    /**
     * Check if current user is staff
     */
    fun isStaff(): Boolean = hasRole("staff")

    private fun getJwt(): Jwt {
        val authentication = SecurityContextHolder.getContext().authentication
            ?: throw IllegalStateException("No authentication in SecurityContext")
        return authentication.principal as? Jwt
            ?: throw IllegalStateException("Principal is not a JWT")
    }
}
