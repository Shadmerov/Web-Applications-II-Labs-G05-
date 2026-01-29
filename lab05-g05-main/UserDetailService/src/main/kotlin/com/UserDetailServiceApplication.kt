package com

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication

/**
 * User Detail Service - A microservice for managing user business data
 * 
 * This service provides CRUD operations for user information including:
 * - User profiles with roles and organization details
 * - Storage quotas and business attributes
 * - User metadata management
 */
@SpringBootApplication
class UserDetailServiceApplication

fun main(args: Array<String>) {
    runApplication<UserDetailServiceApplication>(*args)
}

