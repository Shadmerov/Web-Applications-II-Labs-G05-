package com.security

import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.stereotype.Component
import java.util.UUID

/**
 * Helper for extracting authentication information from JWT tokens
 */
@Component
class AuthenticationHelper {
    
    /**
     * Get the currently authenticated user's username from JWT
     */
    fun getCurrentUsername(): String? {
        val jwt = getJwt() ?: return null
        return jwt.getClaimAsString("preferred_username")
    }
    
    /**
     * Get the currently authenticated user's ID (sub claim) as UUID
     */
    fun getCurrentUserId(): UUID? {
        val jwt = getJwt() ?: return null
        val sub = jwt.getClaimAsString("sub") ?: return null
        return try {
            UUID.fromString(sub)
        } catch (e: IllegalArgumentException) {
            null
        }
    }
    
    /**
     * Get realm roles from the JWT
     */
    fun getCurrentUserRoles(): List<String> {
        val jwt = getJwt() ?: return emptyList()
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
     * Check if current user has admin role
     */
    fun isAdmin(): Boolean = hasRole("admin")
    
    /**
     * Check if current user has manager role
     */
    fun isManager(): Boolean = hasRole("manager")
    
    /**
     * Check if current user has staff role
     */
    fun isStaff(): Boolean = hasRole("staff")
    
    /**
     * Get the JWT from the current security context
     */
    private fun getJwt(): Jwt? {
        val authentication = SecurityContextHolder.getContext().authentication ?: return null
        return authentication.principal as? Jwt
    }
}
