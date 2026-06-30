package com.taivs.socialmedia.controllers;

import com.taivs.socialmedia.dtos.response.ApiResponse;
import com.taivs.socialmedia.dtos.response.FileResponse;
import com.taivs.socialmedia.services.FileService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Map;

@RestController
@RequestMapping("/files")
@RequiredArgsConstructor
@Slf4j
public class FileController {

    private final FileService fileService;

    @PostMapping("/upload")
    public ApiResponse<FileResponse> uploadMedia(@RequestParam("file") MultipartFile file,
            @RequestParam(value = "folder", required = false) String folder) throws IOException {
        log.info("Upload request received for file: {}", file.getOriginalFilename());

        return ApiResponse.<FileResponse>builder()
                .result(fileService.uploadFile(file, folder))
                .message("File uploaded successfully")
                .build();
    }

    @GetMapping("/auth-params")
    public ApiResponse<Map<String, Object>> getAuthParams() {
        return ApiResponse.<Map<String, Object>>builder()
                .result(fileService.getAuthenticationParameters())
                .build();
    }

    @GetMapping("/{fileIdOrName}")
    public ResponseEntity<?> getFile(@PathVariable String fileIdOrName) {
        log.info("Download request received for file: {}", fileIdOrName);

        var fileEntity = fileService.resolveFileEntity(fileIdOrName);

        // Always redirect to remote URL since we only support ImageKit now
        return ResponseEntity.status(HttpStatus.FOUND)
                .header(HttpHeaders.LOCATION, fileEntity.getStoragePath())
                .build();
    }
}
