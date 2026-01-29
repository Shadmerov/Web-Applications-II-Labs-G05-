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

    @GetMapping("/{id}")
    @Operation(
        summary = "Get user by ID",
        description = "Retrieve a specific user by their UUID"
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

    @PostMapping
    @Operation(
        summary = "Create a new user",
        description = "Create a new user with the provided details"
    )
    @ApiResponses(
        value = [
            ApiResponse(
                responseCode = "201",
                description = "User created successfully",
                content = [Content(schema = Schema(implementation = UserDTO::class))]
            ),
            ApiResponse(responseCode = "400", description = "Invalid input")
        ]
    )
    fun createUser(
        @Valid @RequestBody createDTO: CreateUserDTO
    ): ResponseEntity<UserDTO> {
        logger.info("Create user request: email={}, fullName={}", createDTO.email, createDTO.fullName)
        
        val user = userService.createUser(createDTO)
        
        return ResponseEntity.status(HttpStatus.CREATED).body(user)
    }

    @PutMapping("/{id}")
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

