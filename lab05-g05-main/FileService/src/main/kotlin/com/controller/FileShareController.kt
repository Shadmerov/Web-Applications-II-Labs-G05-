package com.controller

import com.client.UserServiceClient
import com.dto.FileShareDTO
import com.dto.FileShareListResponseDTO
import com.dto.ShareFileRequestDTO
import com.model.SharePermission
import com.repository.UploadRepository
import com.security.AuthenticationHelper
import com.security.FileAccessService
import com.service.FileShareService
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.responses.ApiResponses
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import org.slf4j.LoggerFactory
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.bind.annotation.*
import java.util.UUID

/**
 * REST Controller for file sharing operations
 */
@RestController
@RequestMapping("/api/v1/files")
@Tag(name = "File Sharing", description = "File sharing management API")
class FileShareController(
    private val fileShareService: FileShareService,
    private val fileAccessService: FileAccessService,
    private val authHelper: AuthenticationHelper,
    private val userServiceClient: UserServiceClient,
    private val uploadRepository: UploadRepository
) {
    private val logger = LoggerFactory.getLogger(FileShareController::class.java)

    @PreAuthorize("hasAnyRole('staff', 'manager', 'admin')")
    @GetMapping("/{id}/shares")
    @Operation(
        summary = "Get file shares",
        description = "Retrieve all shares for a specific file"
    )
    @ApiResponses(
        value = [
            ApiResponse(responseCode = "200", description = "Successfully retrieved shares"),
            ApiResponse(responseCode = "404", description = "File not found")
        ]
    )
    fun getFileShares(
        @Parameter(description = "File UUID", required = true)
        @PathVariable id: UUID,
        
        @Parameter(description = "Page number", example = "0")
        @RequestParam(defaultValue = "0") page: Int,
        
        @Parameter(description = "Page size", example = "20")
        @RequestParam(defaultValue = "20") size: Int
    ): ResponseEntity<FileShareListResponseDTO> {
        logger.debug("Get file shares request: fileId={}, page={}, size={}", id, page, size)
        
        // Enforce ACL: user must have read access to see shares
        fileAccessService.enforceReadAccess(id)
        
        val sharesPage = fileShareService.getFileShares(id, page, size)
        
        // Fetch latest upload for this file to get metadata
        val upload = uploadRepository.findFirstByFile_IdOrderByCreatedAtDesc(id)
        
        val sharesDTO = sharesPage.map { FileShareDTO.fromEntity(it, upload) }
        val response = FileShareListResponseDTO.fromPage(sharesDTO)
        
        return ResponseEntity.ok(response)
    }

    @PreAuthorize("hasAnyRole('staff', 'manager', 'admin')")
    @PostMapping("/{id}/shares")
    @Operation(
        summary = "Share a file",
        description = "Share a file with a user with specified permission level"
    )
    @ApiResponses(
        value = [
            ApiResponse(responseCode = "201", description = "File shared successfully"),
            ApiResponse(responseCode = "404", description = "File or user not found"),
            ApiResponse(responseCode = "400", description = "Invalid request")
        ]
    )
    fun shareFile(
        @Parameter(description = "File UUID", required = true)
        @PathVariable id: UUID,
        
        @Valid @RequestBody request: ShareFileRequestDTO
    ): ResponseEntity<FileShareDTO> {
        logger.info("Share file request: fileId={}, userId={}, permission={}", 
            id, request.userId, request.permission)
        
        // Enforce ACL: user must have share management access
        fileAccessService.enforceShareManagementAccess(id)
        
        val share = fileShareService.shareFile(id, request.userId, request.permission)
        
        // Fetch latest upload for this file
        val upload = uploadRepository.findFirstByFile_IdOrderByCreatedAtDesc(id)
        
        val dto = FileShareDTO.fromEntity(share, upload)
        
        return ResponseEntity.status(HttpStatus.CREATED).body(dto)
    }

    @PreAuthorize("hasAnyRole('staff', 'manager', 'admin')")
    @GetMapping("/shared-with/{userId}")
    @Operation(
        summary = "Get files shared with user",
        description = "Retrieve all files shared with a specific user"
    )
    @ApiResponses(
        value = [
            ApiResponse(responseCode = "200", description = "Successfully retrieved shared files")
        ]
    )
    fun getFilesSharedWithUser(
        @Parameter(description = "User UUID", required = true)
        @PathVariable userId: UUID,
        
        @Parameter(description = "Page number", example = "0")
        @RequestParam(defaultValue = "0") page: Int,
        
        @Parameter(description = "Page size", example = "20")
        @RequestParam(defaultValue = "20") size: Int
    ): ResponseEntity<FileShareListResponseDTO> {
        logger.debug("Get files shared with user: userId={}, page={}, size={}", userId, page, size)
        
        val sharesPage = fileShareService.getFilesSharedWithUser(userId, page, size)
        
        // Fetch owner names
        val ownerNames = mutableMapOf<UUID, String>()
        sharesPage.content.forEach { share ->
            val ownerId = share.file.ownerId
            if (!ownerNames.containsKey(ownerId)) {
                try {
                    val owner = userServiceClient.getUser(ownerId)
                    if (owner != null) {
                        ownerNames[ownerId] = owner.fullName
                    }
                } catch (e: Exception) {
                    logger.warn("Failed to fetch owner name for id: {}", ownerId)
                }
            }
        }
        
        val sharesDTO = sharesPage.map { share ->
            val upload = uploadRepository.findFirstByFile_IdOrderByCreatedAtDesc(share.file.id!!)
            val dto = FileShareDTO.fromEntity(share, upload)
            dto.ownerName = ownerNames[share.file.ownerId]
            dto
        }
        val response = FileShareListResponseDTO.fromPage(sharesDTO)
        
        return ResponseEntity.ok(response)
    }

    @PreAuthorize("hasAnyRole('staff', 'manager', 'admin')")
    @DeleteMapping("/{id}/shares/{shareId}")
    @Operation(
        summary = "Remove file share",
        description = "Remove a share relationship between a file and a user"
    )
    @ApiResponses(
        value = [
            ApiResponse(responseCode = "204", description = "Share removed successfully"),
            ApiResponse(responseCode = "404", description = "File or share not found")
        ]
    )
    fun removeShare(
        @Parameter(description = "File UUID", required = true)
        @PathVariable id: UUID,
        
        @Parameter(description = "Share UUID", required = true)
        @PathVariable shareId: UUID
    ): ResponseEntity<Void> {
        logger.info("Remove share request: fileId={}, shareId={}", id, shareId)
        
        // Check if user is the recipient of this share
        val currentUserId = authHelper.getCurrentUserId()
        val share = fileShareService.getShare(shareId)
        
        if (currentUserId != null && share.sharedWithUserId == currentUserId) {
             // Allow recipient to remove their own share
             logger.info("User {} removing their own share {}", currentUserId, shareId)
        } else {
             // Enforce ACL: user must have share management access (owner/admin)
             fileAccessService.enforceShareManagementAccess(id)
        }
        
        fileShareService.removeShare(id, shareId)
        
        return ResponseEntity.noContent().build()
    }
}

