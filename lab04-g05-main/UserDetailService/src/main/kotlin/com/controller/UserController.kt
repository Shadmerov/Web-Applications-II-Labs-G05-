package com.controller

import com.dto.CreateUserDTO
import com.dto.UpdateUserDTO
import com.dto.UserDTO
import com.dto.UserListResponseDTO
import com.service.UserService
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.media.Content
import io.swagger.v3.oas.annotations.media.Schema
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.responses.ApiResponses
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import org.slf4j.LoggerFactory
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.web.bind.annotation.*
import java.util.UUID

/**
 * REST Controller for user management operations
 */
@RestController
@RequestMapping("/api/v1/users")
@Tag(name = "Users", description = "User management API")
class UserController(
    private val userService: UserService
) {
    private val logger = LoggerFactory.getLogger(UserController::class.java)

    @GetMapping
    @PreAuthorize("hasAnyRole('staff', 'manager', 'admin')")
    @Operation(
        summary = "List all users",
        description = "Retrieve a paginated list of all users with optional sorting"
    )
    @ApiResponses(
        value = [
            ApiResponse(responseCode = "200", description = "Successfully retrieved users")
        ]
    )
    fun listUsers(
        @Parameter(description = "Page number (0-indexed)", example = "0")
        @RequestParam(defaultValue = "0") page: Int,
        
        @Parameter(description = "Page size", example = "20")
        @RequestParam(defaultValue = "20") size: Int,
        
        @Parameter(description = "Sort criteria (field,direction)", example = "createdAt,desc")
        @RequestParam(defaultValue = "createdAt,desc") sort: String
    ): ResponseEntity<UserListResponseDTO> {
        logger.debug("List users request: page={}, size={}, sort={}", page, size, sort)
        
        val pageResult = userService.getAllUsers(page, size, sort)
        val response = UserListResponseDTO.fromPage(pageResult)
        
        logger.info("Returned {} users (page {}/{})", response.content.size, page, response.totalPages)
        
        return ResponseEntity.ok(response)
    }

    @GetMapping("/me")
    @PreAuthorize("isAuthenticated()")
    @Operation(
        summary = "Get current user profile",
        description = "Retrieve the profile of the currently authenticated user"
    )
    @ApiResponses(
        value = [
            ApiResponse(
                responseCode = "200",
                description = "Current user profile",
                content = [Content(schema = Schema(implementation = UserDTO::class))]
            ),
            ApiResponse(responseCode = "404", description = "User not found")
        ]
    )
    fun getMe(@AuthenticationPrincipal jwt: Jwt): ResponseEntity<UserDTO> {
        val email = jwt.claims["email"] as String?
            ?: throw IllegalArgumentException("Email claim not found in token")
        
        logger.debug("Get me request: email={}", email)

        // Extract role from token
        val roles = jwt.claims["realm_access"] as Map<String, Any>?
        @Suppress("UNCHECKED_CAST")
        val roleList = roles?.get("roles") as? List<String> ?: emptyList()
        
        // Map Keycloak role to DB role
        val dbRole = when {
            roleList.contains("admin") -> com.model.UserRole.ADMIN
            roleList.contains("manager") -> com.model.UserRole.MANAGER
            else -> com.model.UserRole.STAFF
        }
        
        try {
            val user = userService.getUserByEmail(email)
            
            // Extract name from token
            val name = jwt.claims["name"] as String? ?: "Unknown User"
            
            // Sync role or name if changed
            var needsUpdate = false
            var updateDTO = UpdateUserDTO()

            if (user.role != dbRole) {
                logger.info("Syncing user role from token: {} -> {}", user.role, dbRole)
                updateDTO = updateDTO.copy(role = dbRole)
                needsUpdate = true
            }
            
            if (user.fullName != name && name != "Unknown User") {
                logger.info("Syncing user name from token: {} -> {}", user.fullName, name)
                updateDTO = updateDTO.copy(fullName = name)
                needsUpdate = true
            }

            if (needsUpdate) {
                val updatedUser = userService.updateUser(user.id, updateDTO)
                return ResponseEntity.ok(updatedUser)
            }
            
            return ResponseEntity.ok(user)
        } catch (e: com.exception.UserNotFoundException) {
            // Auto-provision user if not found
            logger.info("User not found for email {}, auto-provisioning...", email)
            
            val sub = jwt.claims["sub"] as String
            val name = jwt.claims["name"] as String? ?: "Unknown User"
            
            val newUser = com.dto.CreateUserDTO(
                fullName = name,
                email = email,
                organization = "Example Corp",
                role = dbRole,
                department = null, // User needs to be assigned a department by Admin
                storageQuota = 1073741824, // 1GB default
                notes = "Auto-provisioned from Keycloak"
            )
            
            val createdUser = userService.createProvisionedUser(UUID.fromString(sub), newUser)
            return ResponseEntity.ok(createdUser)
        }
    }

    @GetMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    @Operation(
        summary = "Get user by ID",
        description = "Retrieve a specific user by their UUID. Service accounts can access this for inter-service communication."
    )
    @ApiResponses(
        value = [
            ApiResponse(
                responseCode = "200",
                description = "User found",
                content = [Content(schema = Schema(implementation = UserDTO::class))]
            ),
            ApiResponse(responseCode = "404", description = "User not found")
        ]
    )
    fun getUser(
        @Parameter(description = "User UUID", required = true)
        @PathVariable id: UUID
    ): ResponseEntity<UserDTO> {
        logger.debug("Get user request: id={}", id)
        
        val user = userService.getUserById(id)
        
        return ResponseEntity.ok(user)
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('admin')")
    @Operation(
        summary = "Update user details",
        description = "Update an existing user's information"
    )
    @ApiResponses(
        value = [
            ApiResponse(
                responseCode = "200",
                description = "User updated successfully",
                content = [Content(schema = Schema(implementation = UserDTO::class))]
            ),
            ApiResponse(responseCode = "404", description = "User not found"),
            ApiResponse(responseCode = "400", description = "Invalid input")
        ]
    )
    fun updateUser(
        @Parameter(description = "User UUID", required = true)
        @PathVariable id: UUID,
        
        @Valid @RequestBody updateDTO: UpdateUserDTO
    ): ResponseEntity<UserDTO> {
        logger.info("Update user request: id={}, updates={}", id, updateDTO)
        
        if (!updateDTO.hasUpdates()) {
            return ResponseEntity.badRequest().build()
        }
        
        val user = userService.updateUser(id, updateDTO)
        
        return ResponseEntity.ok(user)
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('admin')")
    @Operation(
        summary = "Delete a user",
        description = "Permanently delete a user from the system"
    )
    @ApiResponses(
        value = [
            ApiResponse(responseCode = "204", description = "User deleted successfully"),
            ApiResponse(responseCode = "404", description = "User not found")
        ]
    )
    fun deleteUser(
        @Parameter(description = "User UUID", required = true)
        @PathVariable id: UUID
    ): ResponseEntity<Void> {
        logger.info("Delete user request: id={}", id)
        
        userService.deleteUser(id)
        
        return ResponseEntity.noContent().build()
    }
}

