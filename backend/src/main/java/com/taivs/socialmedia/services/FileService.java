package com.taivs.socialmedia.services;

import com.taivs.socialmedia.dtos.response.FileResponse;
import com.taivs.socialmedia.models.FileEntity;
import com.taivs.socialmedia.models.User;
import com.taivs.socialmedia.exception.AppException;
import com.taivs.socialmedia.exception.ErrorCode;
import com.taivs.socialmedia.repositories.FileEntityRepository;
import com.taivs.socialmedia.repositories.UserRepository;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public interface FileService {
    public FileResponse uploadFile(MultipartFile file, String folder) throws IOException;
    public FileResponse uploadFile(MultipartFile file) throws IOException;
    public void deleteFile(String fileId);
    public Map<String, Object> getAuthenticationParameters();
    public FileEntity resolveFileEntity(String fileIdOrName);
}
