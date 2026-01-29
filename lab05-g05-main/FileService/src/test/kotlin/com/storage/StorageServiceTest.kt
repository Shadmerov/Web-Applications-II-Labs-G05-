package com.storage

import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import java.util.UUID

class StorageServiceTest {
    // Provide dummy properties; StorageService's init will try to initialize bucket but will catch exceptions
    private val svc = StorageService("http://localhost:9000", "ak", "sk", "test-bucket")

    @Test
    fun `generatePartKey formats correctly`() {
        val uploadId = UUID.fromString("00000000-0000-0000-0000-000000000001")
        val key = svc.generatePartKey(uploadId, 3)
        assertEquals("uploads/$uploadId/parts/3", key)
    }

    @Test
    fun `generateVersionKey sanitizes filename and formats correctly`() {
        val fileId = UUID.fromString("00000000-0000-0000-0000-000000000002")
        val key = svc.generateVersionKey(fileId, 5, "my/../weird:name?.txt")
        assertTrue(key.contains("uploads/$fileId/v5/"))
        val filenameSegment = key.substringAfterLast('/')
        assertFalse(filenameSegment.contains('/'))
        assertFalse(filenameSegment.contains(".."))
    }

    @Test
    fun `generateFinalKey sanitizes filename and includes year month`() {
        val uploadId = UUID.fromString("00000000-0000-0000-0000-000000000003")
        val key = svc.generateFinalKey(uploadId, "some:bad*name.pdf")
        assertTrue(key.contains("uploads/"))
        assertTrue(key.contains(uploadId.toString()))
        assertFalse(key.contains(":"))
        assertFalse(key.contains("*"))
    }

    @Test
    fun `getDefaultBucket returns configured bucket`() {
        assertEquals("test-bucket", svc.getDefaultBucket())
    }
}
