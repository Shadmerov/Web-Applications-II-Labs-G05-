package com.service

import com.entity.DocumentEmbedding
import com.repository.DocumentEmbeddingRepository
import org.slf4j.LoggerFactory
import org.springframework.ai.document.Document
import org.springframework.ai.embedding.EmbeddingModel
import org.springframework.ai.vectorstore.SearchRequest
import org.springframework.ai.vectorstore.VectorStore
import org.springframework.beans.factory.annotation.Value
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.stereotype.Service
import java.util.UUID

/**
 * Service for RAG (Retrieval-Augmented Generation) operations
 * Handles document chunking, embedding generation, and semantic search
 * 
 * NOTE: This service is only active when ai.rag.enabled=true
 * Requires a working embedding model (OpenAI or Ollama, NOT Groq)
 */
@Service
@ConditionalOnProperty(name = ["ai.rag.enabled"], havingValue = "true", matchIfMissing = false)
class RagService(
    private val vectorStore: VectorStore,
    private val embeddingModel: EmbeddingModel,
    private val documentEmbeddingRepository: DocumentEmbeddingRepository
) {
    
    private val logger = LoggerFactory.getLogger(RagService::class.java)

    /**
     * Processes a document by chunking it and storing embeddings
     */
    fun processDocument(
        fileVersionId: UUID,
        fileId: UUID,
        ownerUserId: UUID,
        content: String,
        sensitivity: String?,
        fileName: String? = null
    ) {
        logger.info("Processing document for RAG: fileVersionId=$fileVersionId")
        
        try {
            // Delete existing embeddings for this file version
            documentEmbeddingRepository.deleteByFileVersionId(fileVersionId)
            
            // Split content into chunks
            val chunks = chunkText(content, maxChunkSize = 1000, overlap = 200)
            
            // Create documents for vector store
            val documents = chunks.mapIndexed { index, chunk ->
                // Save to database
                val embedding = DocumentEmbedding(
                    fileVersionId = fileVersionId,
                    fileId = fileId,
                    ownerUserId = ownerUserId,
                    chunkIndex = index,
                    content = chunk,
                    sensitivity = sensitivity
                )
                documentEmbeddingRepository.save(embedding)
                
                // Create Spring AI Document
                Document(
                    chunk,
                    mapOf(
                        "file_version_id" to fileVersionId.toString(),
                        "file_id" to fileId.toString(),
                        "owner_user_id" to ownerUserId.toString(),
                        "chunk_index" to index.toString(),
                        "sensitivity" to (sensitivity ?: "INTERNAL"),
                        "embedding_id" to embedding.id.toString(),
                        "file_name" to (fileName ?: "Unknown")
                    )
                )
            }
            
            // Store in vector database
            vectorStore.add(documents)
            
            logger.info("Successfully created ${chunks.size} embeddings for fileVersionId=$fileVersionId")
            
        } catch (e: Exception) {
            logger.error("Failed to process document for RAG: fileVersionId=$fileVersionId", e)
            throw e
        }
    }

    /**
     * Performs semantic search across all documents accessible to the user
     */
    fun semanticSearch(
        query: String,
        ownerUserId: UUID? = null,
        topK: Int = 5
    ): List<SearchResult> {
        logger.info("Performing semantic search: query='$query', topK=$topK")
        
        try {
            // Build search request
            // Use a lower similarity threshold (0.3) to allow more results
            // The threshold is on a scale of 0-1 where 1 is exact match
            val searchRequest = SearchRequest.query(query)
                .withTopK(topK)
                .withSimilarityThreshold(0.3)
            
            // Filter by owner_user_id to only show user's own documents
            if (ownerUserId != null) {
                searchRequest.withFilterExpression("owner_user_id == '$ownerUserId'")
                logger.debug("Filtering search by owner_user_id: $ownerUserId")
            }
            
            logger.debug("Executing vector similarity search with threshold=0.3, topK=$topK")
            
            // Perform vector similarity search
            val results = vectorStore.similaritySearch(searchRequest) ?: emptyList()
            
            logger.info("Vector search returned ${results.size} results for query='$query'")

            // Convert to search results
            return results.map { doc ->
                val metadata = doc.metadata
                // Spring AI Document has a score property that contains the similarity score
                // The score is typically between 0.0 (no match) and 1.0 (perfect match)
                // Fall back to metadata "distance" or default to 0.5 if not available
                val similarityScore = doc.score?.toDouble() ?: (metadata["distance"] as? Double) ?: 0.5
                
                // Get file name from metadata
                // For older documents without file_name, create a fallback from file_id
                val fileId = metadata["file_id"] as String
                val fileName = metadata["file_name"] as? String 
                    ?: "Document_${fileId.take(8)}"
                
                logger.debug("Document result: fileId=$fileId, fileName=$fileName, score=$similarityScore, content preview=${doc.content.take(50)}...")
                
                SearchResult(
                    content = doc.content,
                    fileVersionId = UUID.fromString(metadata["file_version_id"] as String),
                    fileId = UUID.fromString(fileId),
                    chunkIndex = (metadata["chunk_index"] as String).toInt(),
                    sensitivity = metadata["sensitivity"] as String?,
                    score = similarityScore,
                    fileName = fileName
                )
            }
            
        } catch (e: Exception) {
            logger.error("Semantic search failed: query='$query'", e)
            return emptyList()
        }
    }

    /**
     * Performs RAG query: searches for relevant context and generates answer
     */
    fun ragQuery(
        query: String,
        ownerUserId: UUID? = null,
        chatClient: org.springframework.ai.chat.client.ChatClient
    ): String {
        logger.info("RAG query: query='$query'")
        
        // Step 1: Semantic search for relevant chunks
        val searchResults = semanticSearch(query, ownerUserId, topK = 3)
        
        if (searchResults.isEmpty()) {
            return "I couldn't find any relevant documents to answer your question."
        }
        
        // Step 2: Build context from search results
        val context = searchResults.joinToString("\n\n") { result ->
            "Document (ID: ${result.fileId}, Chunk: ${result.chunkIndex}):\n${result.content}"
        }
        
        // Step 3: Generate answer using LLM with context
        val prompt = """
            Answer the following question based on the provided context.
            If the answer cannot be found in the context, say so.
            
            Context:
            $context
            
            Question: $query
            
            Answer:
        """.trimIndent()
        
        return try {
            chatClient.prompt()
                .user(prompt)
                .call()
                .content() ?: "Failed to generate answer"
        } catch (e: Exception) {
            logger.error("RAG query failed", e)
            "Error generating answer: ${e.message}"
        }
    }

    /**
     * Chunks text into smaller pieces with overlap
     */
    private fun chunkText(text: String, maxChunkSize: Int, overlap: Int): List<String> {
        val chunks = mutableListOf<String>()
        val sentences = text.split(Regex("[.!?]+\\s+"))
        
        var currentChunk = StringBuilder()
        var previousSentences = mutableListOf<String>()
        
        for (sentence in sentences) {
            val trimmedSentence = sentence.trim()
            if (trimmedSentence.isEmpty()) continue
            
            // Check if adding this sentence would exceed max size
            if (currentChunk.length + trimmedSentence.length + 1 > maxChunkSize && currentChunk.isNotEmpty()) {
                // Save current chunk
                chunks.add(currentChunk.toString().trim())
                
                // Start new chunk with overlap
                currentChunk = StringBuilder()
                
                // Add last few sentences for overlap
                val overlapSentences = previousSentences.takeLast(2)
                for (overlapSentence in overlapSentences) {
                    if (currentChunk.length + overlapSentence.length < overlap) {
                        currentChunk.append(overlapSentence).append(". ")
                    }
                }
                
                previousSentences.clear()
            }
            
            // Add sentence to current chunk
            currentChunk.append(trimmedSentence).append(". ")
            previousSentences.add(trimmedSentence)
        }
        
        // Add final chunk
        if (currentChunk.isNotEmpty()) {
            chunks.add(currentChunk.toString().trim())
        }
        
        return chunks
    }
}

/**
 * Result from semantic search
 */
data class SearchResult(
    val content: String,
    val fileVersionId: UUID,
    val fileId: UUID,
    val chunkIndex: Int,
    val sensitivity: String?,
    val score: Double,
    val fileName: String = "Unknown"
)
