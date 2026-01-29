package com

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication

/**
 * AI Processing Service - Processes file uploads asynchronously using AI models
 * 
 * This service:
 * - Consumes file upload events from Kafka
 * - Downloads file content from FileService
 * - Generates AI metadata (summary, tags, sensitivity classification)
 * - Sends metadata back to FileService
 */
@SpringBootApplication
class AIProcessingServiceApplication

fun main(args: Array<String>) {
    runApplication<AIProcessingServiceApplication>(*args)
}
