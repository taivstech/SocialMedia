package com.taivs.socialmedia.services.impl;



import com.taivs.socialmedia.services.*;
import com.taivs.socialmedia.services.FileService;
import com.taivs.socialmedia.dtos.response.FileResponse;
import com.taivs.socialmedia.models.FileEntity;
import com.taivs.socialmedia.models.User;
import com.taivs.socialmedia.exception.AppException;
import com.taivs.socialmedia.exception.ErrorCode;
import com.taivs.socialmedia.repositories.FileEntityRepository;
import com.taivs.socialmedia.repositories.UserRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@Slf4j
public class FileServiceImpl implements FileService {

    private final MediaService mediaService;
    private final FileEntityRepository fileEntityRepository;
    private final UserRepository userRepository;

    @Value("${app.upload.max-file-size:5242880}")
    private long maxFileSize;

    public FileServiceImpl(MediaService mediaService, FileEntityRepository fileEntityRepository, UserRepository userRepository) {
        this.mediaService = mediaService;
        this.fileEntityRepository = fileEntityRepository;
        this.userRepository = userRepository;
    }

    private static final List<String> ALLOWED_IMAGE_TYPES = Arrays.asList("image/jpeg", "image/png", "image/jpg");
    private static final List<String> ALLOWED_VIDEO_TYPES = Arrays.asList("video/mp4", "video/webm");

    @Transactional
    public FileResponse uploadFile(MultipartFile file, String folder) throws IOException {
        validateFile(file);

        log.info("Uploading file: {}", file.getOriginalFilename());

        // Upload to ImageKit via REST API (MediaService)
        Map<String, String> uploadResult = mediaService.uploadFile(file, folder);

        // Get current user
        String userId = SecurityContextHolder.getContext().getAuthentication().getName();
        User user = userRepository.findById(UUID.fromString(userId))
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_EXISTED));

        // Create file entity
        // Use ImageKit fileId as filename to ensure uniqueness
        FileEntity fileMgmt = FileEntity.builder()
                .filename(uploadResult.get("fileId")) // ImageKit fileId is always unique
                .originalFilename(file.getOriginalFilename())
                .contentType(file.getContentType())
                .sizeBytes(Long.parseLong(uploadResult.get("size")))
                .storagePath(uploadResult.get("url"))
                .storageProvider("IMAGEKIT")
                .md5Hash(null) // ImageKit REST API doesn't return MD5 in basic response
                .isPublic(true)
                .owner(user)
                .createdAt(Instant.now())
                .build();

        // Save entity
        fileMgmt = fileEntityRepository.save(fileMgmt);

        log.info("File uploaded successfully: {} (id: {})", file.getOriginalFilename(), fileMgmt.getId());

        return FileResponse.builder()
                .id(fileMgmt.getId())
                .originalFileName(file.getOriginalFilename())
                .url(uploadResult.get("url"))
                .contentType(fileMgmt.getContentType())
                .sizeBytes(fileMgmt.getSizeBytes())
                .createdAt(fileMgmt.getCreatedAt())
                .build();
    }

    // Overload for backward compatibility (defaults to "others" folder)
    @Transactional
    public FileResponse uploadFile(MultipartFile file) throws IOException {
        return uploadFile(file, "others");
    }

    public void deleteFile(String fileId) {
        if (fileId == null || fileId.isBlank())
            return;

        log.info("Deleting file with ID: {}", fileId);
        // Delete from ImageKit via REST API
        mediaService.deleteFile(fileId);
    }

    public Map<String, Object> getAuthenticationParameters() {
        return mediaService.getAuthenticationParameters();
    }

    private void validateFile(MultipartFile file) {
        if (file.getSize() > maxFileSize) {
            throw new AppException(ErrorCode.INVALID_REQUEST,
                    "File size exceeds limit of " + (maxFileSize / (1024 * 1024)) + "MB");
        }
        String contentType = file.getContentType();
        if (contentType == null
                || (!ALLOWED_IMAGE_TYPES.contains(contentType) && !ALLOWED_VIDEO_TYPES.contains(contentType))) {
            throw new AppException(ErrorCode.INVALID_REQUEST, "Invalid file type. Allowed: JPEG, PNG, MP4, WEBM");
        }
    }

    public FileEntity resolveFileEntity(String fileIdOrName) {
        log.info("Resolving file: {}", fileIdOrName);
        try {
            UUID fileId = UUID.fromString(fileIdOrName);
            return fileEntityRepository.findById(fileId)
                    .orElseThrow(() -> new AppException(ErrorCode.FILE_NOT_FOUND));
        } catch (IllegalArgumentException e) {
            return fileEntityRepository.findByFilename(fileIdOrName)
                    .orElseThrow(() -> new AppException(ErrorCode.FILE_NOT_FOUND));
        }
    }
}


