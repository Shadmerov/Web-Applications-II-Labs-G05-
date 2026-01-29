package com.service

import com.dto.CreateUserDTO
import com.dto.UpdateUserDTO
import com.entity.User
import com.exception.UserNotFoundException
import com.model.UserRole
import com.repository.UserRepository
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.mockito.kotlin.*
import org.springframework.data.domain.Page
import org.springframework.data.domain.PageImpl
import org.springframework.data.domain.PageRequest
import java.util.*

class UserServiceTest {
    
    private lateinit var userRepository: UserRepository
    private lateinit var userService: UserService
    
    @BeforeEach
    fun setUp() {
        userRepository = mock()
        userService = UserService(userRepository)
    }
    
    @Test
    fun `createUser should create and return user DTO`() {
        // Given
        val createDTO = CreateUserDTO(
            fullName = "John Doe",
            email = "john@example.com",
            organization = "Acme Corp",
            role = UserRole.ADMIN,
            department = "IT",
            storageQuota = 1000000L,
            notes = "Test user"
        )
        
        val savedUser = User(
            id = UUID.randomUUID(),
            fullName = createDTO.fullName,
            email = createDTO.email,
            organization = createDTO.organization,
            role = createDTO.role,
            department = createDTO.department,
            storageQuota = createDTO.storageQuota,
            notes = createDTO.notes
        )
        
        whenever(userRepository.existsByEmail(createDTO.email)).thenReturn(false)
        whenever(userRepository.save(any())).thenReturn(savedUser)
        
        // When
        val result = userService.createUser(createDTO)
        
        // Then
        assertNotNull(result)
        assertEquals(savedUser.id, result.id)
        assertEquals(createDTO.fullName, result.fullName)
        assertEquals(createDTO.email, result.email)
        assertEquals(createDTO.organization, result.organization)
        assertEquals(createDTO.role, result.role)
        verify(userRepository).existsByEmail(createDTO.email)
        verify(userRepository).save(any())
    }
    
    @Test
    fun `createUser should throw exception when email already exists`() {
        // Given
        val createDTO = CreateUserDTO(
            fullName = "John Doe",
            email = "john@example.com",
            organization = "Acme Corp",
            role = UserRole.ADMIN
        )
        
        whenever(userRepository.existsByEmail(createDTO.email)).thenReturn(true)
        
        // When/Then
        val exception = assertThrows<IllegalArgumentException> {
            userService.createUser(createDTO)
        }
        
        assertTrue(exception.message!!.contains("already exists"))
        verify(userRepository).existsByEmail(createDTO.email)
        verify(userRepository, never()).save(any())
    }
    
    @Test
    fun `getUserById should return user DTO when user exists`() {
        // Given
        val userId = UUID.randomUUID()
        val user = User(
            id = userId,
            fullName = "John Doe",
            email = "john@example.com",
            organization = "Acme Corp",
            role = UserRole.ADMIN
        )
        
        whenever(userRepository.findById(userId)).thenReturn(Optional.of(user))
        
        // When
        val result = userService.getUserById(userId)
        
        // Then
        assertNotNull(result)
        assertEquals(userId, result.id)
        assertEquals(user.fullName, result.fullName)
        verify(userRepository).findById(userId)
    }
    
    @Test
    fun `getUserById should throw exception when user not found`() {
        // Given
        val userId = UUID.randomUUID()
        whenever(userRepository.findById(userId)).thenReturn(Optional.empty())
        
        // When/Then
        assertThrows<UserNotFoundException> {
            userService.getUserById(userId)
        }
        
        verify(userRepository).findById(userId)
    }
    
    @Test
    fun `getAllUsers should return paginated users`() {
        // Given
        val users = listOf(
            User(id = UUID.randomUUID(), fullName = "User 1", email = "user1@test.com", organization = "Org", role = UserRole.VIEWER),
            User(id = UUID.randomUUID(), fullName = "User 2", email = "user2@test.com", organization = "Org", role = UserRole.EDITOR)
        )
        val pageable = PageRequest.of(0, 20)
        val page = PageImpl(users, pageable, 2)
        
        whenever(userRepository.findAll(any<PageRequest>())).thenReturn(page)
        
        // When
        val result = userService.getAllUsers(0, 20, "createdAt,desc")
        
        // Then
        assertNotNull(result)
        assertEquals(2, result.content.size)
        assertEquals(0, result.number)
        assertEquals(20, result.size)
        verify(userRepository).findAll(any<PageRequest>())
    }
    
    @Test
    fun `updateUser should update and return user DTO`() {
        // Given
        val userId = UUID.randomUUID()
        val existingUser = User(
            id = userId,
            fullName = "John Doe",
            email = "john@example.com",
            organization = "Acme Corp",
            role = UserRole.ADMIN
        )
        
        val updateDTO = UpdateUserDTO(
            fullName = "Jane Doe",
            department = "Engineering"
        )
        
        whenever(userRepository.findById(userId)).thenReturn(Optional.of(existingUser))
        whenever(userRepository.findByEmail(any())).thenReturn(null)
        whenever(userRepository.save(any())).thenReturn(existingUser)
        
        // When
        val result = userService.updateUser(userId, updateDTO)
        
        // Then
        assertNotNull(result)
        assertEquals("Jane Doe", existingUser.fullName)
        assertEquals("Engineering", existingUser.department)
        verify(userRepository).findById(userId)
        verify(userRepository).save(existingUser)
    }
    
    @Test
    fun `updateUser should throw exception when user not found`() {
        // Given
        val userId = UUID.randomUUID()
        val updateDTO = UpdateUserDTO(fullName = "New Name")
        
        whenever(userRepository.findById(userId)).thenReturn(Optional.empty())
        
        // When/Then
        assertThrows<UserNotFoundException> {
            userService.updateUser(userId, updateDTO)
        }
        
        verify(userRepository).findById(userId)
        verify(userRepository, never()).save(any())
    }
    
    @Test
    fun `updateUser should reject duplicate email`() {
        // Given
        val userId = UUID.randomUUID()
        val existingUser = User(
            id = userId,
            fullName = "John Doe",
            email = "john@example.com",
            organization = "Acme Corp",
            role = UserRole.ADMIN
        )
        
        val otherUser = User(
            id = UUID.randomUUID(),
            fullName = "Other User",
            email = "other@example.com",
            organization = "Other Corp",
            role = UserRole.VIEWER
        )
        
        val updateDTO = UpdateUserDTO(email = "other@example.com")
        
        whenever(userRepository.findById(userId)).thenReturn(Optional.of(existingUser))
        whenever(userRepository.findByEmail("other@example.com")).thenReturn(otherUser)
        
        // When/Then
        val exception = assertThrows<IllegalArgumentException> {
            userService.updateUser(userId, updateDTO)
        }
        
        assertTrue(exception.message!!.contains("already taken"))
        verify(userRepository).findById(userId)
        verify(userRepository, never()).save(any())
    }
    
    @Test
    fun `deleteUser should delete user when exists`() {
        // Given
        val userId = UUID.randomUUID()
        val user = User(
            id = userId,
            fullName = "John Doe",
            email = "john@example.com",
            organization = "Acme Corp",
            role = UserRole.ADMIN
        )
        
        whenever(userRepository.findById(userId)).thenReturn(Optional.of(user))
        doNothing().whenever(userRepository).delete(user)
        
        // When
        userService.deleteUser(userId)
        
        // Then
        verify(userRepository).findById(userId)
        verify(userRepository).delete(user)
    }
    
    @Test
    fun `deleteUser should throw exception when user not found`() {
        // Given
        val userId = UUID.randomUUID()
        whenever(userRepository.findById(userId)).thenReturn(Optional.empty())
        
        // When/Then
        assertThrows<UserNotFoundException> {
            userService.deleteUser(userId)
        }
        
        verify(userRepository).findById(userId)
        verify(userRepository, never()).delete(any())
    }
    
    @Test
    fun `userExists should return true when user exists`() {
        // Given
        val userId = UUID.randomUUID()
        whenever(userRepository.existsById(userId)).thenReturn(true)
        
        // When
        val result = userService.userExists(userId)
        
        // Then
        assertTrue(result)
        verify(userRepository).existsById(userId)
    }
    
    @Test
    fun `userExists should return false when user does not exist`() {
        // Given
        val userId = UUID.randomUUID()
        whenever(userRepository.existsById(userId)).thenReturn(false)
        
        // When
        val result = userService.userExists(userId)
        
        // Then
        assertFalse(result)
        verify(userRepository).existsById(userId)
    }
}


