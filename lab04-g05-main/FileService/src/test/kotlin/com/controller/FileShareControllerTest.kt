package com.controller

import com.dto.FileShareDTO
import com.dto.ShareFileRequestDTO
import com.model.SharePermission
import com.service.FileShareService
import org.junit.jupiter.api.Test
import org.mockito.kotlin.whenever
import org.mockito.kotlin.any
import org.springframework.beans.factory.annotation.Autowired
import com.client.UserServiceClient
import com.security.AuthenticationHelper
import com.security.FileAccessService
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest
import org.springframework.boot.test.mock.mockito.MockBean
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.*
import com.fasterxml.jackson.module.kotlin.jacksonObjectMapper
import java.util.UUID

@WebMvcTest(FileShareController::class)
@AutoConfigureMockMvc(addFilters = false)
@org.springframework.test.context.TestPropertySource(properties = ["spring.docker.compose.enabled=false"]) 
class FileShareControllerTest {
    @Autowired
    private lateinit var mvc: MockMvc

    @MockBean
    private lateinit var fileShareService: FileShareService

    @MockBean
    private lateinit var fileAccessService: FileAccessService

    @MockBean
    private lateinit var authHelper: AuthenticationHelper

    @MockBean
    private lateinit var userServiceClient: UserServiceClient

    @MockBean
    private lateinit var uploadRepository: com.repository.UploadRepository

    private val mapper = jacksonObjectMapper()

    @Test
    fun `POST share file returns 201 with DTO`() {
        val fileId = UUID.randomUUID()
        val userId = UUID.randomUUID()
        val request = ShareFileRequestDTO(userId = userId, permission = SharePermission.READ)

        val returned = FileShareDTO(
            id = UUID.randomUUID(),
            fileId = fileId,
            sharedWithUserId = userId,
            permission = SharePermission.READ,
            createdAt = java.time.Instant.now(),
            updatedAt = java.time.Instant.now()
        )

        whenever(fileShareService.shareFile(any(), any(), any())).thenReturn(com.entity.FileShare(
            id = returned.id,
            file = com.entity.File(id = fileId, ownerId = UUID.randomUUID()),
            sharedWithUserId = returned.sharedWithUserId,
            permission = returned.permission
        ))

        mvc.perform(post("/api/v1/files/$fileId/shares")
            .contentType(MediaType.APPLICATION_JSON)
            .content(mapper.writeValueAsString(request)))
            .andExpect(status().isCreated)
            .andExpect(jsonPath("$.sharedWithUserId").exists())
            .andExpect(jsonPath("$.permission").value("READ"))
    }
}
