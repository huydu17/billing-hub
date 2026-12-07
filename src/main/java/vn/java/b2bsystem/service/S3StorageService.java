package vn.java.b2bsystem.service;

import org.springframework.web.multipart.MultipartFile;

public interface S3StorageService {
    String uploadImage(MultipartFile file, String folder);
}
