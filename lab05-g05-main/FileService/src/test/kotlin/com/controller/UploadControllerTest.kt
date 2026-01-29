package com.controller

import com.service.UploadService
import com.storage.StorageService
import org.junit.jupiter.api.Test
import org.mockito.kotlin.whenever
import org.mockito.kotlin.any
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest
import org.springframework.boot.test.mock.mockito.MockBean
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.*
import java.util.UUID

import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc

@WebMvcTest(UploadController::class)
@AutoConfigureMockMvc(addFilters = false)
@org.springframework.test.context.TestPropertySource(properties = ["spring.docker.compose.enabled=false"]) 
class UploadControllerTest {
    @Autowired
    private lateinit var mvc: MockMvc

    @MockBean
    private lateinit var uploadService: UploadService

    @MockBean
    private lateinit var storageService: StorageService

    @Test
    fun `OPTIONS uploads returns tus headers`() {
        mvc.perform(options("/uploads"))
            .andExpect(status().isOk)
            .andExpect(header().exists("Tus-Resumable"))
            .andExpect(header().exists("Tus-Version"))
            .andExpect(header().exists("Tus-Extension"))
    }

    @Test
    fun `POST create upload returns 201 with Location`() {
        val id = UUID.randomUUID()
        whenever(uploadService.createUpload(any(), any())).thenReturn(id)

        mvc.perform(post("/uploads")
            .header("Tus-Resumable", "1.0.0")
            .header("Upload-Length", "100")
            .header("Upload-Metadata", "filename dGVzdC50eHQ="))
            .andExpect(status().isCreated)
            .andExpect(header().exists("Location"))
            .andExpect(header().string("Upload-Offset", "0"))
    }
}
