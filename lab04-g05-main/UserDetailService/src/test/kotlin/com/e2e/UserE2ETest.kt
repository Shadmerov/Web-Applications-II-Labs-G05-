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
import org.springframework.boot.test.mock.mockito.MockBean
import org.springframework.security.oauth2.jwt.JwtDecoder
import org.springframework.security.oauth2.jwt.Jwt
import org.mockito.kotlin.whenever
import org.mockito.kotlin.any
import java.util.*
import java.time.Instant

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

    @Autowired
    private lateinit var userService: com.service.UserService

    @MockBean
    private lateinit var jwtDecoder: JwtDecoder
    
    companion object {
        // Using docker-compose instance (localhost:5432) for E2E in CI/local dev.
    }
    
    private fun baseUrl(): String = "http://localhost:$port/api/v1/users"

    @BeforeEach
    fun setUp() {
        val claims = mapOf(
            "realm_access" to mapOf("roles" to listOf("admin"))
        )
        val jwt = Jwt(
            "valid-token",
            Instant.now(),
            Instant.now().plusSeconds(3600),
            mapOf("alg" to "none"),
            claims
        )
        whenever(jwtDecoder.decode(any())).thenReturn(jwt)
    }
    
    @Test
    fun `should retrieve user by ID via REST API`() {
        // Given - create a user first
        val randomEmail = "jane-${UUID.randomUUID()}@example.com"
        val createDTO = CreateUserDTO(
            fullName = "Jane Doe",
            email = randomEmail,
            organization = "Test Corp",
            role = UserRole.MANAGER
        )
        
        val createdUser = userService.createProvisionedUser(UUID.randomUUID(), createDTO)
        val userId = createdUser.id
        
        val headers = HttpHeaders()
        headers.contentType = MediaType.APPLICATION_JSON
        headers.setBearerAuth("valid-token")
        
        // When
        val getResponse = restTemplate.exchange(
            "${baseUrl()}/$userId",
            HttpMethod.GET,
            HttpEntity(null, headers),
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
        val headers = HttpHeaders()
        headers.contentType = MediaType.APPLICATION_JSON
        headers.setBearerAuth("valid-token")

        // Given - create multiple users
        for (i in 1..3) {
            val randomEmail = "user$i-${UUID.randomUUID()}@test.com"
            val createDTO = CreateUserDTO(
                fullName = "User $i",
                email = randomEmail,
                organization = "Org",
                role = UserRole.STAFF
            )
            userService.createProvisionedUser(UUID.randomUUID(), createDTO)
        }
        
        // When
        val response = restTemplate.exchange(
            "${baseUrl()}?page=0&size=2",
            HttpMethod.GET,
            HttpEntity(null, headers),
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
        val headers = HttpHeaders()
        headers.contentType = MediaType.APPLICATION_JSON
        headers.setBearerAuth("valid-token")

        // Given - create a user
        val randomEmail = "update-${UUID.randomUUID()}@test.com"
        val createDTO = CreateUserDTO(
            fullName = "Original Name",
            email = randomEmail,
            organization = "Org",
            role = UserRole.STAFF
        )
        val createdUser = userService.createProvisionedUser(UUID.randomUUID(), createDTO)
        val userId = createdUser.id
        
        val updateDTO = UpdateUserDTO(
            fullName = "Updated Name",
            department = "Engineering"
        )
        
        // When
        val updateRequest = HttpEntity(updateDTO, headers)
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
        val headers = HttpHeaders()
        headers.contentType = MediaType.APPLICATION_JSON
        headers.setBearerAuth("valid-token")

        // Given - create a user
        val createDTO = CreateUserDTO(
            fullName = "To Delete",
            email = "delete@test.com",
            organization = "Org",
            role = UserRole.STAFF
        )
        val createdUser = userService.createProvisionedUser(UUID.randomUUID(), createDTO)
        val userId = createdUser.id
        
        // When
        val deleteResponse = restTemplate.exchange(
            "${baseUrl()}/$userId",
            HttpMethod.DELETE,
            HttpEntity(null, headers),
            Void::class.java
        )
        
        // Then
        assertEquals(HttpStatus.NO_CONTENT, deleteResponse.statusCode)
        
        // Verify user is deleted
        val getResponse = restTemplate.exchange(
            "${baseUrl()}/$userId",
            HttpMethod.GET,
            HttpEntity(null, headers),
            Map::class.java
        )
        assertEquals(HttpStatus.NOT_FOUND, getResponse.statusCode)
    }
    
    @Test
    fun `should return 404 for non-existent user`() {
        val headers = HttpHeaders()
        headers.setBearerAuth("valid-token")

        // When
        val response = restTemplate.exchange(
            "${baseUrl()}/${UUID.randomUUID()}",
            HttpMethod.GET,
            HttpEntity(null, headers),
            Map::class.java
        )
        
        // Then
        assertEquals(HttpStatus.NOT_FOUND, response.statusCode)
    }
}

