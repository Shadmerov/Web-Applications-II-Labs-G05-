package com.controller

import com.dto.FileShareDTO
import com.dto.FileShareListResponseDTO
import com.dto.ShareFileRequestDTO
import com.model.SharePermission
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
import org.springframework.web.bind.annotation.*
import java.util.UUID

/**
 * REST Controller for file sharing operations
 */
@RestController
@RequestMapping("/api/v1/files")
@Tag(name = "File Sharing", description = "File sharing management API")
class FileShareController(
    private val fileShareService: FileShareService
) {
    private val logger = LoggerFactory.getLogger(FileShareController::class.java)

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
        
        val sharesPage = fileShareService.getFileShares(id, page, size)
        val sharesDTO = sharesPage.map { FileShareDTO.fromEntity(it) }
        val response = FileShareListResponseDTO.fromPage(sharesDTO)
        
        return ResponseEntity.ok(response)
    }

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
        
        val share = fileShareService.shareFile(id, request.userId, request.permission)
        val dto = FileShareDTO.fromEntity(share)
        
        return ResponseEntity.status(HttpStatus.CREATED).body(dto)
    }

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
        val sharesDTO = sharesPage.map { FileShareDTO.fromEntity(it) }
        val response = FileShareListResponseDTO.fromPage(sharesDTO)
        
        return ResponseEntity.ok(response)
    }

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
        
        fileShareService.removeShare(id, shareId)
        
        return ResponseEntity.noContent().build()
    }
}

