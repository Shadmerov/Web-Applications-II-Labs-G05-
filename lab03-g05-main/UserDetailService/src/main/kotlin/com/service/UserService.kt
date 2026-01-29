package com.service

import com.dto.CreateUserDTO
import com.dto.UpdateUserDTO
import com.dto.UserDTO
import com.entity.User
import com.exception.UserNotFoundException
import com.repository.UserRepository
import org.slf4j.LoggerFactory
import org.springframework.data.domain.Page
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Sort
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.util.UUID

/**
 * Service layer for user management operations
 */
@Service
class UserService(
    private val userRepository: UserRepository
) {
    private val logger = LoggerFactory.getLogger(UserService::class.java)

    /**
     * Create a new user
     */
    @Transactional
    fun createUser(dto: CreateUserDTO): UserDTO {
        logger.info("Creating user: email={}, fullName={}", dto.email, dto.fullName)
        
        // Check if user with email already exists
        if (userRepository.existsByEmail(dto.email)) {
            logger.warn("User with email already exists: {}", dto.email)
            throw IllegalArgumentException("User with email ${dto.email} already exists")
        }
        
        val user = User(
            id = null,
            fullName = dto.fullName,
            email = dto.email,
            organization = dto.organization,
            role = dto.role,
            department = dto.department,
            storageQuota = dto.storageQuota,
            notes = dto.notes
        )
        
        val savedUser = userRepository.save(user)
        logger.info("Created user: id={}, email={}", savedUser.id, savedUser.email)
        
        return UserDTO.fromEntity(savedUser)
    }

    /**
     * Get all users with pagination
     */
    @Transactional(readOnly = true)
    fun getAllUsers(
        page: Int = 0,
        size: Int = 20,
        sort: String = "createdAt,desc"
    ): Page<UserDTO> {
        logger.debug("Getting all users: page={}, size={}, sort={}", page, size, sort)
        
        val sortFields = parseSort(sort)
        val pageable = PageRequest.of(page, size, sortFields)
        
        return userRepository.findAll(pageable).map { UserDTO.fromEntity(it) }
    }

    /**
     * Get user by ID
     */
    @Transactional(readOnly = true)
    fun getUserById(id: UUID): UserDTO {
        logger.debug("Getting user by ID: {}", id)
        
        val user = userRepository.findById(id)
            .orElseThrow { UserNotFoundException("User with ID $id not found") }
        
        return UserDTO.fromEntity(user)
    }

    /**
     * Update user details
     */
    @Transactional
    fun updateUser(id: UUID, dto: UpdateUserDTO): UserDTO {
        logger.info("Updating user: id={}, updates={}", id, dto)
        
        val user = userRepository.findById(id)
            .orElseThrow { UserNotFoundException("User with ID $id not found") }
        
        // Update fields if provided
        dto.fullName?.let { user.fullName = it }
        dto.email?.let { 
            // Check if new email is already taken by another user
            val existingUser = userRepository.findByEmail(it)
            if (existingUser != null && existingUser.id != user.id) {
                throw IllegalArgumentException("Email $it is already taken by another user")
            }
            user.email = it 
        }
        dto.organization?.let { user.organization = it }
        dto.role?.let { user.role = it }
        dto.department?.let { user.department = it }
        dto.storageQuota?.let { user.storageQuota = it }
        dto.notes?.let { user.notes = it }
        
        val savedUser = userRepository.save(user)
        logger.info("Updated user: id={}, email={}", savedUser.id, savedUser.email)
        
        return UserDTO.fromEntity(savedUser)
    }

    /**
     * Delete user
     */
    @Transactional
    fun deleteUser(id: UUID) {
        logger.info("Deleting user: id={}", id)
        
        val user = userRepository.findById(id)
            .orElseThrow { UserNotFoundException("User with ID $id not found") }
        
        userRepository.delete(user)
        logger.info("Deleted user: id={}, email={}", id, user.email)
    }

    /**
     * Check if user exists
     */
    @Transactional(readOnly = true)
    fun userExists(id: UUID): Boolean {
        return userRepository.existsById(id)
    }

    /**
     * Parse sort parameter into Sort object
     */
    private fun parseSort(sortParam: String): Sort {
        val parts = sortParam.split(",")
        val orders = mutableListOf<Sort.Order>()
        
        var i = 0
        while (i < parts.size) {
            val field = parts[i].trim()
            val direction = if (i + 1 < parts.size) {
                try {
                    Sort.Direction.fromString(parts[i + 1].trim())
                } catch (e: Exception) {
                    Sort.Direction.ASC
                }.also { i++ }
            } else {
                Sort.Direction.ASC
            }
            orders.add(Sort.Order(direction, field))
            i++
        }
        
        return if (orders.isEmpty()) {
            Sort.by(Sort.Direction.DESC, "createdAt")
        } else {
            Sort.by(orders)
        }
    }
}

