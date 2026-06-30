package com.taivs.socialmedia.controllers;

import com.taivs.socialmedia.services.FileService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;

/**
 * Backward-compatible file download endpoint.
 *
 * Some existing DB records (avatar/cover/post media) still point to:
 *   /api/file/media/{fileName}
 *
 * New uploads should use /api/files/{fileIdOrName} via FileController.
 */
@RestController
@RequestMapping("/file/media")
@RequiredArgsConstructor
@Slf4j
public class LegacyFileController {

    private final FileService fileService;

    @GetMapping("/{fileIdOrName}")
    public ResponseEntity<?> getFile(@PathVariable String fileIdOrName) throws IOException {
        log.info("Legacy download request received for file: {}", fileIdOrName);

        var fileEntity = fileService.resolveFileEntity(fileIdOrName);
        if (fileEntity.getStorageProvider() != null && !"LOCAL".equalsIgnoreCase(fileEntity.getStorageProvider())) {
            return ResponseEntity.status(HttpStatus.FOUND)
                    .header(HttpHeaders.LOCATION, fileEntity.getStoragePath())
                    .build();
        }

        // Method getFile() removed - use resolveFileEntity() instead
        // or implement redirect to storagePathFileEntity fileEntity = fileService.resolveFileEntity(fileIdOrName);
        return ResponseEntity.status(HttpStatus.MOVED_PERMANENTLY)
                .header(HttpHeaders.LOCATION, fileEntity.getStoragePath())
                .build();
    }
}

