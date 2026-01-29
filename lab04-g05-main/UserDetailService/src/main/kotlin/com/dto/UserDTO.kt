package com.dto

import com.entity.User
import com.model.UserRole
import jakarta.validation.constraints.Email
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotNull
import java.util.UUID

/**
 * DTO for creating a new user
 */
data class CreateUserDTO(
    @field:NotBlank(message = "Full name is required")
    val fullName: String,
    
    @field:NotBlank(message = "Email is required")
    @field:Email(message = "Email must be valid")
    val email: String,
    
    @field:NotBlank(message = "Organization is required")
    val organization: String,
    
    @field:NotNull(message = "Role is required")
    val role: UserRole,
    
    val department: String? = null,
    
    val storageQuota: Long? = null,
    
    val notes: String? = null
)

/**
 * DTO for updating user details
 */
data class UpdateUserDTO(
    val fullName: String? = null,
    val email: String? = null,
    val organization: String? = null,
    val role: UserRole? = null,
    val department: String? = null,
    val storageQuota: Long? = null,
    val notes: String? = null
) {
    fun hasUpdates(): Boolean {
        return fullName != null || email != null || organization != null || 
               role != null || department != null || storageQuota != null || notes != null
    }
}

/**
 * DTO for user response
 */
data class UserDTO(
    val id: UUID,
    val fullName: String,
    val email: String,
    val organization: String,
    val role: UserRole,
    val department: String?,
    val storageQuota: Long?,
    val notes: String?,
    val createdAt: java.time.Instant,
    val updatedAt: java.time.Instant
) {
    companion object {
        fun fromEntity(user: User): UserDTO {
            return UserDTO(
                id = user.id ?: throw IllegalStateException("User ID is null"),
                fullName = user.fullName,
                email = user.email,
                organization = user.organization,
                role = user.role,
                department = user.department,
                storageQuota = user.storageQuota,
                notes = user.notes,
                createdAt = user.createdAt,
                updatedAt = user.updatedAt
            )
        }
    }
}

/**
 * DTO for paginated user list response
 */
data class UserListResponseDTO(
    val content: List<UserDTO>,
    val page: Int,
    val size: Int,
    val totalElements: Long,
    val totalPages: Int,
    val first: Boolean,
    val last: Boolean
) {
    companion object {
        fun fromPage(page: org.springframework.data.domain.Page<UserDTO>): UserListResponseDTO {
            return UserListResponseDTO(
                content = page.content,
                page = page.number,
                size = page.size,
                totalElements = page.totalElements,
                totalPages = page.totalPages,
                first = page.isFirst,
                last = page.isLast
            )
        }
    }
}

