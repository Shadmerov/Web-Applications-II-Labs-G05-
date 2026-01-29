package com.client

import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.http.HttpStatus
import org.springframework.security.oauth2.client.OAuth2AuthorizeRequest
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientManager
import org.springframework.stereotype.Component
import org.springframework.web.client.HttpClientErrorException
import org.springframework.web.client.RestClient
import java.util.UUID

/**
 * REST client for communicating with UserDetailService
 */
@Component
class UserServiceClient(
    @Value("\${user-service.url:http://localhost:8081}") private val userServiceUrl: String,
    private val authorizedClientManager: OAuth2AuthorizedClientManager
) {
    private val logger = LoggerFactory.getLogger(UserServiceClient::class.java)
    
    private val restClient = RestClient.builder()
        .baseUrl(userServiceUrl)
        .requestInterceptor { request, body, execution ->
            try {
                val authorizeRequest = OAuth2AuthorizeRequest
                    .withClientRegistrationId("keycloak")
                    .principal("fileservice-service-account")
                    .build()
                
                val authorizedClient = authorizedClientManager.authorize(authorizeRequest)
                val token = authorizedClient?.accessToken?.tokenValue
                
                if (token != null) {
                    request.headers.setBearerAuth(token)
                } else {
                    logger.warn("Failed to obtain access token for service-to-service communication")
                }
            } catch (e: Exception) {
                logger.error("Error obtaining access token", e)
            }
            
            execution.execute(request, body)
        }
        .build()
    
    /**
     * Check if a user exists
     */
    fun userExists(userId: UUID): Boolean {
        return try {
            restClient.get()
                .uri("/api/v1/users/{id}", userId)
                .retrieve()
                .toBodilessEntity()
            true
        } catch (e: HttpClientErrorException) {
            if (e.statusCode == HttpStatus.NOT_FOUND) {
                logger.debug("User not found: {}", userId)
                false
            } else {
                logger.error("Error checking user existence: {}", userId, e)
                throw RuntimeException("Failed to check user existence: ${e.message}", e)
            }
        } catch (e: Exception) {
            logger.error("Unexpected error checking user existence: {}", userId, e)
            throw RuntimeException("Failed to check user existence: ${e.message}", e)
        }
    }
    
    /**
     * Get user details (optional, for future use)
     */
    fun getUser(userId: UUID): UserDTO? {
        return try {
            restClient.get()
                .uri("/api/v1/users/{id}", userId)
                .retrieve()
                .body(UserDTO::class.java)
        } catch (e: HttpClientErrorException) {
            if (e.statusCode == HttpStatus.NOT_FOUND) {
                null
            } else {
                logger.error("Error getting user: {}", userId, e)
                throw RuntimeException("Failed to get user: ${e.message}", e)
            }
        } catch (e: Exception) {
            logger.error("Unexpected error getting user: {}", userId, e)
            throw RuntimeException("Failed to get user: ${e.message}", e)
        }
    }
    
    /**
     * DTO for user response from UserDetailService
     */
    data class UserDTO(
        val id: UUID,
        val fullName: String,
        val email: String,
        val organization: String,
        val role: String,
        val department: String?,
        val storageQuota: Long?,
        val notes: String?,
        val createdAt: String,
        val updatedAt: String
    )
}

