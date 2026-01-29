package com.integration

import com.dto.CreateUserDTO
import com.dto.UpdateUserDTO
import com.model.UserRole
import com.repository.UserRepository
import com.service.UserService
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest
import org.springframework.context.annotation.Import
import org.springframework.test.context.TestPropertySource
import java.util.*

@DataJpaTest
@Import(UserService::class)
@TestPropertySource(properties = [
    "spring.jpa.hibernate.ddl-auto=create-drop",
    "spring.flyway.enabled=false",
    "spring.docker.compose.enabled=false",
    "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect",
    "spring.datasource.driver-class-name=org.h2.Driver"
])
class UserIntegrationTest {
    
    @Autowired
    private lateinit var userRepository: UserRepository
    
    @Autowired
    private lateinit var userService: UserService
    
    @BeforeEach
    fun setUp() {
        userRepository.deleteAll()
    }
    
    @Test
    fun `should create and retrieve user`() {
        // Given
        val createDTO = CreateUserDTO(
            fullName = "John Doe",
            email = "john@example.com",
            organization = "Acme Corp",
            role = UserRole.ADMIN,
            department = "IT",
            storageQuota = 1000000L
        )
        
        // When
        val userId = UUID.randomUUID()
        val created = userService.createProvisionedUser(userId, createDTO)
        
        // Then
        assertEquals(userId, created.id)
        assertEquals(createDTO.fullName, created.fullName)
        assertEquals(createDTO.email, created.email)
        assertEquals(createDTO.organization, created.organization)
        assertEquals(createDTO.role, created.role)
        assertNotNull(created.createdAt)
        assertNotNull(created.updatedAt)
        
        // Verify persistence
        val retrieved = userService.getUserById(created.id)
        assertEquals(created.id, retrieved.id)
        assertEquals(created.email, retrieved.email)
    }
    
    @Test
    fun `should list users with pagination`() {
        // Given
        val users = listOf(
            CreateUserDTO("User 1", "user1@test.com", "Org", UserRole.STAFF),
            CreateUserDTO("User 2", "user2@test.com", "Org", UserRole.MANAGER),
            CreateUserDTO("User 3", "user3@test.com", "Org", UserRole.ADMIN)
        )
        users.forEach { userService.createProvisionedUser(UUID.randomUUID(), it) }
        
        // When
        val page1 = userService.getAllUsers(0, 2, "createdAt,asc")
        
        // Then
        assertEquals(2, page1.content.size)
        assertEquals(3, page1.totalElements)
        assertEquals(2, page1.totalPages)
        assertTrue(page1.isFirst)
        assertFalse(page1.isLast)
    }
    
    @Test
    fun `should update user details`() {
        // Given
        val userId = UUID.randomUUID()
        val created = userService.createProvisionedUser(
            userId,
            CreateUserDTO("John Doe", "john@example.com", "Acme", UserRole.STAFF)
        )
        val updateDTO = UpdateUserDTO(
            fullName = "Jane Doe",
            department = "Engineering",
            role = UserRole.MANAGER
        )
        
        // When
        val updated = userService.updateUser(created.id, updateDTO)
        
        // Then
        assertEquals(created.id, updated.id)
        assertEquals("Jane Doe", updated.fullName)
        assertEquals("Engineering", updated.department)
        assertEquals(UserRole.MANAGER, updated.role)
        assertEquals("john@example.com", updated.email) // Unchanged
    }
    
    @Test
    fun `should delete user`() {
        // Given
        val userId = UUID.randomUUID()
        val created = userService.createProvisionedUser(
            userId,
            CreateUserDTO("John Doe", "john@example.com", "Acme", UserRole.STAFF)
        )
        assertTrue(userService.userExists(created.id))
        
        // When
        userService.deleteUser(created.id)
        
        // Then
        assertFalse(userService.userExists(created.id))
    }
    
    @Test
    fun `should enforce unique email constraint`() {
        // Given
        userService.createProvisionedUser(
            UUID.randomUUID(),
            CreateUserDTO("John Doe", "john@example.com", "Acme", UserRole.STAFF)
        )
        
        // When/Then
        val exception = assertThrows<IllegalArgumentException> {
            userService.createProvisionedUser(
                UUID.randomUUID(),
                CreateUserDTO("Jane Doe", "john@example.com", "Acme", UserRole.STAFF)
            )
        }
        
        assertTrue(exception.message!!.contains("already exists"))
    }
    
    @Test
    fun `should sort users correctly`() {
        // Given
        val users = listOf(
            CreateUserDTO("Alice", "alice@test.com", "Org", UserRole.STAFF),
            CreateUserDTO("Bob", "bob@test.com", "Org", UserRole.MANAGER),
            CreateUserDTO("Charlie", "charlie@test.com", "Org", UserRole.ADMIN)
        )
        users.forEach { userService.createProvisionedUser(UUID.randomUUID(), it) }
        
        // When - sort by fullName ascending
        val sorted = userService.getAllUsers(0, 10, "fullName,asc")
        
        // Then
        assertEquals(3, sorted.content.size)
        assertEquals("Alice", sorted.content[0].fullName)
        assertEquals("Bob", sorted.content[1].fullName)
        assertEquals("Charlie", sorted.content[2].fullName)
    }
}


