package com.service

import io.github.bucket4j.Bandwidth
import io.github.bucket4j.Bucket
import io.github.bucket4j.Refill
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Service
import java.time.Duration
import java.util.concurrent.ConcurrentHashMap

/**
 * Rate limiting service for AI API calls
 * 
 * Implements token bucket algorithm to prevent exceeding LLM provider quotas
 * - Configurable requests per minute
 * - Per-user and global rate limiting
 * - Prevents quota exhaustion and API throttling
 */
@Service
class RateLimitService(
    @Value("\${ai.rate-limit.requests-per-minute:20}") private val requestsPerMinute: Long,
    @Value("\${ai.rate-limit.burst-capacity:30}") private val burstCapacity: Long,
    @Value("\${ai.rate-limit.enabled:true}") private val rateLimitEnabled: Boolean
) {
    
    private val logger = LoggerFactory.getLogger(RateLimitService::class.java)
    
    // Global rate limiter for all AI requests
    private val globalBucket: Bucket = createBucket(requestsPerMinute, burstCapacity)
    
    // Per-user rate limiters
    private val userBuckets = ConcurrentHashMap<String, Bucket>()
    
    /**
     * Check if request is allowed under rate limit
     * 
     * @param userId Optional user ID for per-user limiting
     * @return true if request is allowed, false if rate limit exceeded
     */
    fun tryConsume(userId: String? = null): Boolean {
        if (!rateLimitEnabled) {
            return true
        }

        // Check global rate limit
        if (!globalBucket.tryConsume(1)) {
            logger.warn("Global rate limit exceeded. Requests/min: $requestsPerMinute")
            return false
        }

        // Check per-user rate limit if userId provided
        if (userId != null) {
            val userBucket = userBuckets.computeIfAbsent(userId) {
                // Per-user limit: 50% of global limit
                createBucket(requestsPerMinute / 2, burstCapacity / 2)
            }
            
            if (!userBucket.tryConsume(1)) {
                logger.warn("User rate limit exceeded for userId: $userId")
                return false
            }
        }

        logger.debug("Rate limit check passed. Remaining tokens: ${globalBucket.availableTokens}")
        return true
    }

    /**
     * Block until rate limit allows the request (with timeout)
     * 
     * @param userId Optional user ID for per-user limiting
     * @param timeoutSeconds Maximum seconds to wait
     * @return true if acquired within timeout, false otherwise
     */
    fun waitForPermit(userId: String? = null, timeoutSeconds: Long = 30): Boolean {
        if (!rateLimitEnabled) {
            return true
        }

        val startTime = System.currentTimeMillis()
        val timeoutMillis = timeoutSeconds * 1000

        while (true) {
            if (tryConsume(userId)) {
                return true
            }

            if (System.currentTimeMillis() - startTime > timeoutMillis) {
                logger.error("Rate limit wait timeout after ${timeoutSeconds}s for userId: $userId")
                return false
            }

            // Wait before retry
            Thread.sleep(500)
        }
    }

    /**
     * Get current rate limit statistics
     */
    fun getStatistics(): RateLimitStats {
        return RateLimitStats(
            enabled = rateLimitEnabled,
            requestsPerMinute = requestsPerMinute,
            burstCapacity = burstCapacity,
            globalAvailableTokens = globalBucket.availableTokens,
            activeUsers = userBuckets.size
        )
    }

    /**
     * Create a token bucket with specified capacity
     */
    private fun createBucket(tokensPerMinute: Long, burstCapacity: Long): Bucket {
        val refill = Refill.intervally(tokensPerMinute, Duration.ofMinutes(1))
        val limit = Bandwidth.classic(burstCapacity, refill)
        return Bucket.builder()
            .addLimit(limit)
            .build()
    }

    /**
     * Clear inactive user buckets (for memory management)
     */
    fun cleanupInactiveBuckets() {
        // Remove buckets that are full (haven't been used recently)
        userBuckets.entries.removeIf { (_, bucket) ->
            bucket.availableTokens == burstCapacity / 2
        }
        logger.info("Cleaned up inactive user buckets. Active users: ${userBuckets.size}")
    }
}

/**
 * Rate limit statistics data class
 */
data class RateLimitStats(
    val enabled: Boolean,
    val requestsPerMinute: Long,
    val burstCapacity: Long,
    val globalAvailableTokens: Long,
    val activeUsers: Int
)
