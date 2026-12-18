package com.ruoyi.tool.pdf.storage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.storage.ObjectStorageService;
import com.ruoyi.common.storage.StoredObject;
import com.ruoyi.framework.storage.StorageProperties;
import com.ruoyi.tool.pdf.config.PdfConvertProperties;
import com.ruoyi.tool.pdf.domain.PdfConvertDownload;

class PdfConvertSourceStorageServiceTest
{
    @TempDir
    Path tempDir;

    @Test
    @SuppressWarnings("unchecked")
    void shouldUploadSourceToCosAndGenerateTemporaryUrl() throws Exception
    {
        PdfConvertStorageService localStorage = mock(PdfConvertStorageService.class);
        ObjectProvider<ObjectStorageService> provider = mock(ObjectProvider.class);
        ObjectStorageService cosStorage = mock(ObjectStorageService.class);
        when(provider.getIfAvailable()).thenReturn(cosStorage);

        StorageProperties storageProperties = new StorageProperties();
        storageProperties.setType("cos");
        PdfConvertSourceStorageService service = createService(localStorage, provider, storageProperties);

        byte[] content = "%PDF-1.4\n".getBytes(StandardCharsets.UTF_8);
        MockMultipartFile file = new MockMultipartFile("file", "invoice.pdf", "application/pdf", content);
        when(cosStorage.store(anyString(), any(InputStream.class), eq((long) content.length), eq("application/pdf")))
                .thenAnswer(invocation -> new StoredObject(invocation.getArgument(0), content.length));
        when(cosStorage.generateTemporaryUrl(anyString(), eq(Duration.ofMinutes(60))))
                .thenReturn("https://bucket.cos.ap-shanghai.myqcloud.com/signed.pdf");

        StoredPdfFile stored = service.storeSource(file, 7L, "abc123");

        assertTrue(stored.objectKey().startsWith("tool/pdf-convert/source/"));
        assertTrue(stored.objectKey().endsWith("/abc123.pdf"));
        assertEquals(content.length, stored.size());
        assertEquals("https://bucket.cos.ap-shanghai.myqcloud.com/signed.pdf",
                service.buildSourceUrl(stored.objectKey(), "abc123"));
        assertThrows(ServiceException.class,
                () -> service.getSourceDownload(stored.objectKey(), "invoice.pdf"));

        service.deleteSource(stored.objectKey());

        verify(cosStorage).delete(stored.objectKey());
        verify(localStorage, never()).delete(anyString());
    }

    @Test
    @SuppressWarnings("unchecked")
    void shouldKeepLocalSourceFlowWhenCosIsDisabled() throws Exception
    {
        PdfConvertStorageService localStorage = mock(PdfConvertStorageService.class);
        ObjectProvider<ObjectStorageService> provider = mock(ObjectProvider.class);
        when(provider.getIfAvailable()).thenReturn(null);
        when(localStorage.resolve(anyString()))
                .thenAnswer(invocation -> tempDir.resolve((String) invocation.getArgument(0)));

        StorageProperties storageProperties = new StorageProperties();
        storageProperties.setType("local");
        PdfConvertProperties properties = new PdfConvertProperties();
        properties.setPublicBaseUrl("https://wps.example.com/");
        PdfConvertSourceStorageService service = createService(localStorage, provider, storageProperties, properties);

        byte[] content = "%PDF-1.4\n".getBytes(StandardCharsets.UTF_8);
        MockMultipartFile file = new MockMultipartFile("file", "invoice.pdf", "application/pdf", content);

        StoredPdfFile stored = service.storeSource(file, 9L, "local-token");

        assertTrue(stored.objectKey().startsWith("source/9/"));
        assertEquals("https://wps.example.com/open/pdf-convert/source/local-token.pdf",
                service.buildSourceUrl(stored.objectKey(), "local-token"));
        PdfConvertDownload download = service.getSourceDownload(stored.objectKey(), "invoice.pdf");
        assertEquals(tempDir.resolve(stored.objectKey()), download.path());
        assertEquals(content.length, stored.size());

        service.deleteSource(stored.objectKey());

        verify(localStorage).delete(stored.objectKey());
    }

    private PdfConvertSourceStorageService createService(
            PdfConvertStorageService localStorage,
            ObjectProvider<ObjectStorageService> provider,
            StorageProperties storageProperties)
    {
        return createService(localStorage, provider, storageProperties, new PdfConvertProperties());
    }

    private PdfConvertSourceStorageService createService(
            PdfConvertStorageService localStorage,
            ObjectProvider<ObjectStorageService> provider,
            StorageProperties storageProperties,
            PdfConvertProperties properties)
    {
        PdfConvertSourceStorageService service = new PdfConvertSourceStorageService(
                localStorage, provider, storageProperties, properties);
        ReflectionTestUtils.setField(service, "ruoyiDomain", "http://localhost:8086");
        return service;
    }
}
