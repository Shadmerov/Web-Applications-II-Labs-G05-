package com.e2e

import com.dto.CreateUserDTO
import com.dto.UpdateUserDTO
import com.model.UserRole
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.web.client.TestRestTemplate
import org.springframework.boot.test.web.server.LocalServerPort
import org.springframework.http.*
import org.springframework.test.context.TestPropertySource
import java.util.*

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestPropertySource(properties = [
    "spring.docker.compose.enabled=false",
    "spring.datasource.url=jdbc:postgresql://localhost:5432/postgres",
    "spring.datasource.username=postgres",
    "spring.datasource.password=postgres"
])
class UserE2ETest {
    
    @LocalServerPort
    private var port: Int = 0
    
    @Autowired
    private lateinit var restTemplate: TestRestTemplate
    
    companion object {
        // Using docker-compose instance (localhost:5432) for E2E in CI/local dev.
    }
    
    private fun baseUrl(): String = "http://localhost:$port/api/v1/users"
    
    @Test
    fun `should create user via REST API`() {
        // Given
        val createDTO = CreateUserDTO(
            fullName = "John Doe",
            email = "john@example.com",
            organization = "Acme Corp",
            role = UserRole.ADMIN,
            department = "IT",
            storageQuota = 1000000L
        )
        
        val headers = HttpHeaders()
        headers.contentType = MediaType.APPLICATION_JSON
        val request = HttpEntity(createDTO, headers)
        
        // When
        val response = restTemplate.exchange(
            baseUrl(),
            HttpMethod.POST,
            request,
            Map::class.java
        )
        
        // Then
        assertEquals(HttpStatus.CREATED, response.statusCode)
        assertNotNull(response.body)
        assertNotNull(response.body!!["id"])
        assertEquals(createDTO.fullName, response.body!!["fullName"])
        assertEquals(createDTO.email, response.body!!["email"])
    }
    
    @Test
    fun `should retrieve user by ID via REST API`() {
        // Given - create a user first
        val createDTO = CreateUserDTO(
            fullName = "Jane Doe",
            email = "jane@example.com",
            organization = "Test Corp",
            role = UserRole.EDITOR
        )
        
        val createHeaders = HttpHeaders()
        createHeaders.contentType = MediaType.APPLICATION_JSON
        val createRequest = HttpEntity(createDTO, createHeaders)
        val createResponse = restTemplate.exchange(
            baseUrl(),
            HttpMethod.POST,
            createRequest,
            Map::class.java
        )
        val userId = UUID.fromString(createResponse.body!!["id"].toString())
        
        // When
        val getResponse = restTemplate.getForEntity(
            "${baseUrl()}/$userId",
            Map::class.java
        )
        
        // Then
        assertEquals(HttpStatus.OK, getResponse.statusCode)
        assertNotNull(getResponse.body)
        assertEquals(userId.toString(), getResponse.body!!["id"].toString())
        assertEquals(createDTO.fullName, getResponse.body!!["fullName"])
    }
    
    @Test
    fun `should list users with pagination via REST API`() {
        // Given - create multiple users
        for (i in 1..3) {
            val createDTO = CreateUserDTO(
                fullName = "User $i",
                email = "user$i@test.com",
                organization = "Org",
                role = UserRole.VIEWER
            )
            val headers = HttpHeaders()
            headers.contentType = MediaType.APPLICATION_JSON
            restTemplate.exchange(
                baseUrl(),
                HttpMethod.POST,
                HttpEntity(createDTO, headers),
                Map::class.java
            )
        }
        
        // When
        val response = restTemplate.getForEntity(
            "${baseUrl()}?page=0&size=2",
            Map::class.java
        )
        
        // Then
        assertEquals(HttpStatus.OK, response.statusCode)
        assertNotNull(response.body)
        val content = response.body!!["content"] as List<*>
        assertTrue(content.size <= 2)
    }
    
    @Test
    fun `should update user via REST API`() {
        // Given - create a user
        val createDTO = CreateUserDTO(
            fullName = "Original Name",
            email = "update@test.com",
            organization = "Org",
            role = UserRole.VIEWER
        )
        val createHeaders = HttpHeaders()
        createHeaders.contentType = MediaType.APPLICATION_JSON
        val createResponse = restTemplate.exchange(
            baseUrl(),
            HttpMethod.POST,
            HttpEntity(createDTO, createHeaders),
            Map::class.java
        )
        val userId = UUID.fromString(createResponse.body!!["id"].toString())
        
        val updateDTO = UpdateUserDTO(
            fullName = "Updated Name",
            department = "Engineering"
        )
        
        // When
        val updateHeaders = HttpHeaders()
        updateHeaders.contentType = MediaType.APPLICATION_JSON
        val updateRequest = HttpEntity(updateDTO, updateHeaders)
        val updateResponse = restTemplate.exchange(
            "${baseUrl()}/$userId",
            HttpMethod.PUT,
            updateRequest,
            Map::class.java
        )
        
        // Then
        assertEquals(HttpStatus.OK, updateResponse.statusCode)
        assertNotNull(updateResponse.body)
        assertEquals("Updated Name", updateResponse.body!!["fullName"])
        assertEquals("Engineering", updateResponse.body!!["department"])
    }
    
    @Test
    fun `should delete user via REST API`() {
        // Given - create a user
        val createDTO = CreateUserDTO(
            fullName = "To Delete",
            email = "delete@test.com",
            organization = "Org",
            role = UserRole.VIEWER
        )
        val createHeaders = HttpHeaders()
        createHeaders.contentType = MediaType.APPLICATION_JSON
        val createResponse = restTemplate.exchange(
            baseUrl(),
            HttpMethod.POST,
            HttpEntity(createDTO, createHeaders),
            Map::class.java
        )
        val userId = UUID.fromString(createResponse.body!!["id"].toString())
        
        // When
        val deleteResponse = restTemplate.exchange(
            "${baseUrl()}/$userId",
            HttpMethod.DELETE,
            null,
            Void::class.java
        )
        
        // Then
        assertEquals(HttpStatus.NO_CONTENT, deleteResponse.statusCode)
        
        // Verify user is deleted
        val getResponse = restTemplate.getForEntity(
            "${baseUrl()}/$userId",
            Map::class.java
        )
        assertEquals(HttpStatus.NOT_FOUND, getResponse.statusCode)
    }
    
    @Test
    fun `should return 404 for non-existent user`() {
        // When
        val response = restTemplate.getForEntity(
            "${baseUrl()}/${UUID.randomUUID()}",
            Map::class.java
        )
        
        // Then
        assertEquals(HttpStatus.NOT_FOUND, response.statusCode)
    }
    
    @Test
    fun `should return 400 for invalid email`() {
        // Given
        val createDTO = CreateUserDTO(
            fullName = "Test User",
            email = "invalid-email",
            organization = "Org",
            role = UserRole.VIEWER
        )
        val headers = HttpHeaders()
        headers.contentType = MediaType.APPLICATION_JSON
        val request = HttpEntity(createDTO, headers)
        
        // When
        val response = restTemplate.exchange(
            baseUrl(),
            HttpMethod.POST,
            request,
            Map::class.java
        )
        
        // Then
        assertEquals(HttpStatus.BAD_REQUEST, response.statusCode)
    }
}

