package com.controller

import org.slf4j.LoggerFactory
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.http.ResponseEntity
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.bind.annotation.*

/**
 * Fallback REST Controller when RAG is disabled
 * Returns appropriate error messages indicating RAG is not available
 */
@RestController
@RequestMapping("/api/v1/rag")
@ConditionalOnProperty(name = ["ai.rag.enabled"], havingValue = "false", matchIfMissing = true)
class RagDisabledController {
    
    private val logger = LoggerFactory.getLogger(RagDisabledController::class.java)

    @PostMapping("/search")
    @PreAuthorize("isAuthenticated()")
    fun semanticSearch(@RequestBody request: Map<String, Any>): ResponseEntity<Map<String, Any>> {
        logger.warn("RAG search requested but RAG is disabled")
        return ResponseEntity.ok(mapOf(
            "query" to (request["query"] ?: ""),
            "results" to emptyList<Any>(),
            "message" to "RAG (semantic search) is disabled. To enable, set ai.rag.enabled=true and configure an embedding provider (OpenAI or Ollama)."
        ))
    }

    @PostMapping("/query")
    @PreAuthorize("isAuthenticated()")
    fun ragQuery(@RequestBody request: Map<String, Any>): ResponseEntity<Map<String, Any>> {
        logger.warn("RAG query requested but RAG is disabled")
        return ResponseEntity.ok(mapOf(
            "query" to (request["query"] ?: ""),
            "answer" to "RAG (AI-powered Q&A) is currently disabled. The system can still generate file summaries, tags, and sensitivity classifications. To enable RAG search, configure ai.rag.enabled=true with an embedding provider.",
            "sources" to emptyList<Any>()
        ))
    }
}
