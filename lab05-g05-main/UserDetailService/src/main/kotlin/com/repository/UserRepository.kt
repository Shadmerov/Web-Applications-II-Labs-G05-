package com.repository

import com.entity.User
import com.model.UserRole
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository
import java.util.UUID

/**
 * Repository for User entities
 */
@Repository
interface UserRepository : JpaRepository<User, UUID> {
    /**
     * Find user by email
     */
    fun findByEmail(email: String): User?
    
    /**
     * Check if user exists by email
     */
    fun existsByEmail(email: String): Boolean
    
    /**
     * Find users by organization
     */
    fun findByOrganization(organization: String, pageable: Pageable): Page<User>
    
    /**
     * Find users by role
     */
    fun findByRole(role: UserRole, pageable: Pageable): Page<User>
    
    /**
     * Find users by organization and role
     */
    fun findByOrganizationAndRole(organization: String, role: UserRole, pageable: Pageable): Page<User>
}

