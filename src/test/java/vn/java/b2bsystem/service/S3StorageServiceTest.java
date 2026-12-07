package vn.java.b2bsystem.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectResponse;
import vn.java.b2bsystem.exception.ApiException;
import vn.java.b2bsystem.service.implementation.S3StorageServiceImpl;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class S3StorageServiceTest {

    @Mock
    private ObjectProvider<S3Client> s3ClientProvider;

    @Mock
    private S3Client s3Client;

    private S3StorageServiceImpl s3StorageService;

    @BeforeEach
    void setUp() {
        s3StorageService = new S3StorageServiceImpl(s3ClientProvider);
        ReflectionTestUtils.setField(s3StorageService, "s3Enabled", true);
        ReflectionTestUtils.setField(s3StorageService, "bucketName", "billing-hub-assets");
        ReflectionTestUtils.setField(s3StorageService, "region", "ap-southeast-1");
        ReflectionTestUtils.setField(s3StorageService, "publicUrlPrefix", "");
    }

    @Test
    @DisplayName("Upload ảnh PNG hợp lệ lên AWS S3 trả về URL public đúng chuẩn")
    void uploadImage_Success() {
        MockMultipartFile file = new MockMultipartFile(
                "file", "avatar.png", "image/png", new byte[]{1, 2, 3, 4}
        );
        when(s3ClientProvider.getIfAvailable()).thenReturn(s3Client);
        when(s3Client.putObject(any(PutObjectRequest.class), any(RequestBody.class)))
                .thenReturn(PutObjectResponse.builder().build());

        String url = s3StorageService.uploadImage(file, "avatars/user-1");

        assertNotNull(url);
        assertTrue(url.startsWith("https://billing-hub-assets.s3.ap-southeast-1.amazonaws.com/avatars/user-1/"));
        assertTrue(url.endsWith(".png"));
        verify(s3Client, times(1)).putObject(any(PutObjectRequest.class), any(RequestBody.class));
    }

    @Test
    @DisplayName("Từ chối file không phải định dạng ảnh (PDF/EXE)")
    void uploadImage_InvalidContentType_ThrowsException() {
        MockMultipartFile file = new MockMultipartFile(
                "file", "malware.pdf", "application/pdf", new byte[]{1, 2, 3}
        );

        assertThrows(ApiException.class, () -> s3StorageService.uploadImage(file, "logos"));
        verifyNoInteractions(s3Client);
    }

    @Test
    @DisplayName("Từ chối ảnh vượt quá 5MB")
    void uploadImage_TooLarge_ThrowsException() {
        byte[] oversized = new byte[5 * 1024 * 1024 + 10];
        MockMultipartFile file = new MockMultipartFile(
                "file", "huge.jpg", "image/jpeg", oversized
        );

        assertThrows(ApiException.class, () -> s3StorageService.uploadImage(file, "logos"));
        verifyNoInteractions(s3Client);
    }

    @Test
    @DisplayName("Báo lỗi rõ ràng khi chưa bật AWS_S3_ENABLED")
    void uploadImage_WhenS3Disabled_ThrowsException() {
        ReflectionTestUtils.setField(s3StorageService, "s3Enabled", false);
        MockMultipartFile file = new MockMultipartFile(
                "file", "logo.png", "image/png", new byte[]{1, 2, 3}
        );

        ApiException ex = assertThrows(ApiException.class, () -> s3StorageService.uploadImage(file, "logos"));
        assertTrue(ex.getMessage().contains("AWS_S3_ENABLED"));
    }
}
