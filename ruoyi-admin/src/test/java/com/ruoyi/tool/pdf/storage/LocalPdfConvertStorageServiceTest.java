package com.ruoyi.tool.pdf.storage;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class LocalPdfConvertStorageServiceTest
{
    @Test
    void shouldBuildSafeDocxResultName()
    {
        assertEquals("quarter-report.docx",
                LocalPdfConvertStorageService.resultName("quarter-report.PDF"));
        assertEquals("risk-file.docx",
                LocalPdfConvertStorageService.resultName("risk/file.pdf"));
        assertEquals("document.docx",
                LocalPdfConvertStorageService.resultName("  .pdf"));
    }
}
