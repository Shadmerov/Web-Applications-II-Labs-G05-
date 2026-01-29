package com.controller

import com.service.RagService
import com.service.SearchResult
import org.slf4j.LoggerFactory
import org.springframework.ai.chat.client.ChatClient
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.http.ResponseEntity
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.security.core.Authentication
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken
import org.springframework.web.bind.annotation.*
import java.util.UUID

/**
 * REST Controller for RAG (Retrieval-Augmented Generation) operations
 * 
 * NOTE: This controller is only active when ai.rag.enabled=true
 * Requires a working embedding model (OpenAI or Ollama, NOT Groq)
 */
@RestController
@RequestMapping("/api/v1/rag")
@ConditionalOnProperty(name = ["ai.rag.enabled"], havingValue = "true", matchIfMissing = false)
class RagController(
    private val ragService: RagService,
    private val chatClient: ChatClient
) {
    
    private val logger = LoggerFactory.getLogger(RagController::class.java)

    /**
     * Semantic search endpoint
     * Searches for documents similar to the query
     */
    @PostMapping("/search")
    @PreAuthorize("isAuthenticated()")
    fun semanticSearch(
        @RequestBody request: SearchRequest,
        authentication: Authentication
    ): ResponseEntity<SearchResponse> {
        logger.info("Semantic search request: query='${request.query}'")
        
        // Extract user ID from JWT 'sub' claim
        val userId = extractUserIdFromJwt(authentication)
        logger.debug("Extracted userId from JWT: $userId")
        
        val results = ragService.semanticSearch(
            query = request.query,
            ownerUserId = userId,
            topK = request.topK ?: 5
        )
        
        return ResponseEntity.ok(SearchResponse(
            query = request.query,
            results = results.map { result ->
                // Use actual file name from metadata, with chunk info for multi-chunk documents
                val displayName = if (result.chunkIndex > 0) {
                    "${result.fileName} (chunk ${result.chunkIndex + 1})"
                } else {
                    result.fileName
                }
                // Truncate content for excerpt display (first 200 chars)
                val excerpt = if (result.content.length > 200) result.content.take(200) + "..." else result.content
                // Ensure score is a valid number (default to 0.5 if NaN or negative)
                val normalizedScore = if (result.score.isNaN() || result.score < 0) 0.5 else result.score.coerceIn(0.0, 1.0)
                
                SearchResultDto(
                    content = result.content,
                    fileId = result.fileId,
                    chunkIndex = result.chunkIndex,
                    score = normalizedScore,
                    sensitivity = result.sensitivity,
                    // Frontend-friendly fields
                    fileName = displayName,
                    relevanceScore = normalizedScore,
                    excerpt = excerpt
                )
            }
        ))
    }

    /**
     * RAG query endpoint
     * Performs semantic search and generates answer using LLM
     */
    @PostMapping("/query")
    @PreAuthorize("isAuthenticated()")
    fun ragQuery(
        @RequestBody request: QueryRequest,
        authentication: Authentication
    ): ResponseEntity<QueryResponse> {
        logger.info("RAG query request: query='${request.query}'")
        
        // Extract user ID from JWT 'sub' claim
        val userId = extractUserIdFromJwt(authentication)
        logger.debug("Extracted userId from JWT: $userId")
        
        val answer = ragService.ragQuery(
            query = request.query,
            ownerUserId = userId,
            chatClient = chatClient
        )
        
        return ResponseEntity.ok(QueryResponse(
            query = request.query,
            answer = answer
        ))
    }
    
    /**
     * Extract user ID (UUID) from JWT token's 'sub' claim
     */
    private fun extractUserIdFromJwt(authentication: Authentication): UUID? {
        return try {
            when (authentication) {
                is JwtAuthenticationToken -> {
                    val sub = authentication.token.claims["sub"] as? String
                    logger.debug("JWT sub claim: $sub")
                    sub?.let { UUID.fromString(it) }
                }
                else -> {
                    logger.warn("Unknown authentication type: ${authentication::class.simpleName}")
                    null
                }
            }
        } catch (e: Exception) {
            logger.error("Failed to extract user ID from JWT", e)
            null
        }
    }
}

/**
 * Request DTOs
 */
data class SearchRequest(
    val query: String,
    val topK: Int? = 5
)

data class QueryRequest(
    val query: String
)

/**
 * Response DTOs
 */
data class SearchResponse(
    val query: String,
    val results: List<SearchResultDto>
)

data class SearchResultDto(
    val content: String,
    val fileId: UUID,
    val chunkIndex: Int,
    val score: Double,
    val sensitivity: String?,
    // Frontend-friendly fields
    val fileName: String,
    val relevanceScore: Double,
    val excerpt: String
)

data class QueryResponse(
    val query: String,
    val answer: String
)
