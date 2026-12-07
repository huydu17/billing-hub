package vn.java.b2bsystem.service.implementation;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import vn.java.b2bsystem.exception.ApiException;
import vn.java.b2bsystem.service.S3StorageService;

import java.io.IOException;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class S3StorageServiceImpl implements S3StorageService {

    public static final long MAX_IMAGE_SIZE_BYTES = 5L * 1024 * 1024; // 5MB

    private static final Map<String, String> ALLOWED_CONTENT_TYPES = Map.of(
            "image/jpeg", "jpg",
            "image/jpg", "jpg",
            "image/png", "png",
            "image/webp", "webp"
    );

    private final ObjectProvider<S3Client> s3ClientProvider;

    @Value("${aws.s3.enabled:false}")
    private boolean s3Enabled;

    @Value("${aws.s3.bucket-name:}")
    private String bucketName;

    @Value("${aws.s3.region:ap-southeast-1}")
    private String region;

    @Value("${aws.s3.public-url-prefix:}")
    private String publicUrlPrefix;

    @Override
    public String uploadImage(MultipartFile file, String folder) {
        validateImageFile(file);

        S3Client s3Client = s3ClientProvider.getIfAvailable();
        if (!s3Enabled || s3Client == null || bucketName == null || bucketName.isBlank()) {
            throw new ApiException(
                    "Tính năng lưu trữ ảnh AWS S3 chưa được bật. Vui lòng cấu hình AWS_S3_ENABLED=true và AWS_S3_BUCKET trong biến môi trường.");
        }

        String contentType = file.getContentType() != null ? file.getContentType().toLowerCase() : "image/png";
        String extension = ALLOWED_CONTENT_TYPES.getOrDefault(contentType, "png");
        String sanitizedFolder = (folder != null && !folder.isBlank())
                ? folder.replaceAll("^/+|/+$", "")
                : "uploads";
        String objectKey = sanitizedFolder + "/" + UUID.randomUUID() + "." + extension;

        try {
            PutObjectRequest putRequest = PutObjectRequest.builder()
                    .bucket(bucketName.trim())
                    .key(objectKey)
                    .contentType(contentType)
                    .contentLength(file.getSize())
                    .build();

            s3Client.putObject(putRequest, RequestBody.fromInputStream(file.getInputStream(), file.getSize()));

            String publicUrl = buildPublicUrl(objectKey);
            log.info("Đã upload ảnh lên AWS S3 thành công: {}", publicUrl);
            return publicUrl;
        } catch (IOException ex) {
            log.error("Lỗi đọc dữ liệu ảnh khi upload S3: {}", ex.getMessage(), ex);
            throw new ApiException("Không thể đọc nội dung tệp ảnh để tải lên.");
        } catch (Exception ex) {
            log.error("Lỗi khi upload tệp lên AWS S3 (bucket={}): {}", bucketName, ex.getMessage(), ex);
            throw new ApiException("Tải ảnh lên AWS S3 thất bại: " + ex.getMessage());
        }
    }

    private void validateImageFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new ApiException("Vui lòng chọn một tệp ảnh hợp lệ để tải lên.");
        }
        if (file.getSize() > MAX_IMAGE_SIZE_BYTES) {
            throw new ApiException("Dung lượng ảnh vượt quá giới hạn cho phép (tối đa 5MB).");
        }
        String contentType = file.getContentType() != null ? file.getContentType().toLowerCase() : "";
        if (!ALLOWED_CONTENT_TYPES.containsKey(contentType)) {
            throw new ApiException("Định dạng ảnh không được hỗ trợ. Chỉ chấp nhận JPG, PNG hoặc WEBP.");
        }
    }

    private String buildPublicUrl(String objectKey) {
        if (publicUrlPrefix != null && !publicUrlPrefix.isBlank()) {
            String base = publicUrlPrefix.replaceAll("/+$", "");
            return base + "/" + objectKey;
        }
        return String.format("https://%s.s3.%s.amazonaws.com/%s", bucketName.trim(), region.trim(), objectKey);
    }
}
