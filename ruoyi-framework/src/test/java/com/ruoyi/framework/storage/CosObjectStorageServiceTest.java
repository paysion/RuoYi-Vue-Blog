package com.ruoyi.framework.storage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.ByteArrayInputStream;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import com.qcloud.cos.COSClient;
import com.qcloud.cos.model.GeneratePresignedUrlRequest;
import com.qcloud.cos.model.PutObjectRequest;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class CosObjectStorageServiceTest
{
    @Test
    void shouldStoreAndSignTemporaryObject() throws Exception
    {
        COSClient cosClient = mock(COSClient.class);
        StorageProperties properties = new StorageProperties();
        properties.setType("cos");
        properties.getCos().setBucket("test-bucket");
        when(cosClient.generatePresignedUrl(any(GeneratePresignedUrlRequest.class)))
                .thenReturn(new URL("https://test-bucket.cos.ap-shanghai.myqcloud.com/signed.pdf"));
        CosObjectStorageService service = new CosObjectStorageService(properties, cosClient);
        byte[] content = "%PDF-1.4\n".getBytes(StandardCharsets.UTF_8);

        assertEquals("https://test-bucket.cos.ap-shanghai.myqcloud.com/signed.pdf",
                service.generateTemporaryUrl("tool/pdf-convert/source/a.pdf", Duration.ofMinutes(60)));
        assertEquals(content.length, service.store("tool/pdf-convert/source/a.pdf",
                new ByteArrayInputStream(content), content.length, "application/pdf").size());
        service.delete("tool/pdf-convert/source/a.pdf");

        ArgumentCaptor<PutObjectRequest> putCaptor = ArgumentCaptor.forClass(PutObjectRequest.class);
        verify(cosClient).putObject(putCaptor.capture());
        assertEquals("test-bucket", putCaptor.getValue().getBucketName());
        assertEquals("tool/pdf-convert/source/a.pdf", putCaptor.getValue().getKey());
        assertEquals("application/pdf", putCaptor.getValue().getMetadata().getContentType());
        verify(cosClient).deleteObject("test-bucket", "tool/pdf-convert/source/a.pdf");
    }
}
