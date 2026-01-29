package com.controller

import com.service.FileService
import com.service.UploadService
import org.junit.jupiter.api.Test
import org.mockito.kotlin.whenever
import org.mockito.kotlin.any
import org.mockito.kotlin.eq
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest
import org.springframework.boot.test.mock.mockito.MockBean
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.*
import java.util.UUID

@WebMvcTest(FileVersionController::class)
@org.springframework.test.context.TestPropertySource(properties = ["spring.docker.compose.enabled=false"]) 
class FileVersionControllerTest {
    @Autowired
    private lateinit var mvc: MockMvc

    @MockBean
    private lateinit var fileService: FileService

    @MockBean
    private lateinit var uploadService: UploadService

    @MockBean
    private lateinit var fileRepository: com.repository.FileRepository

    @Test
    fun `POST create version upload returns 201 and Location`() {
        val fileId = UUID.randomUUID()
        val uploadId = UUID.randomUUID()

            // Mock that the file exists in repository
            whenever(fileRepository.findById(eq(fileId))).thenReturn(java.util.Optional.of(
                com.entity.File(id = fileId, ownerId = UUID.randomUUID())
            ))

            whenever(uploadService.createUploadForFile(any(), any(), any())).thenReturn(uploadId)

        mvc.perform(post("/api/v1/files/$fileId/versions")
            .header("Tus-Resumable", "1.0.0")
            .header("Upload-Length", "200")
            .header("Upload-Metadata", "filename dXBkYXRlZC50eHQ="))
            .andExpect(status().isCreated)
            .andExpect(header().exists("Location"))
            .andExpect(header().string("Upload-Offset", "0"))
    }
}
