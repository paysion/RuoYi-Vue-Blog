package com.ruoyi.web.controller.common;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.net.URI;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.ruoyi.common.storage.ImageStorageService;

class MediaControllerTest
{
    @Test
    void shouldRedirectToResolvedStorageUrl() throws Exception
    {
        ImageStorageService storageService = mock(ImageStorageService.class);
        when(storageService.resolveTargetUrl("blog/article/2026/12/18/a.png"))
                .thenReturn("https://pasion-blog-1304846545.cos.ap-shanghai.myqcloud.com/blog/article/2026/12/18/a.png");
        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(new MediaController(storageService)).build();

        mockMvc.perform(get("/media/blog/article/2026/12/18/a.png"))
                .andExpect(status().isFound())
                .andExpect(header().string("Location",
                        "https://pasion-blog-1304846545.cos.ap-shanghai.myqcloud.com/blog/article/2026/12/18/a.png"));
    }

    @Test
    void shouldReturnBadRequestForIllegalObjectKey() throws Exception
    {
        ImageStorageService storageService = mock(ImageStorageService.class);
        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(new MediaController(storageService)).build();

        mockMvc.perform(get("/media/blog/.."))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldDecodeEncodedChineseObjectKeyBeforeRedirecting() throws Exception
    {
        ImageStorageService storageService = mock(ImageStorageService.class);
        when(storageService.resolveTargetUrl("blog/中文 图.png"))
                .thenReturn("https://pasion-blog-1304846545.cos.ap-shanghai.myqcloud.com/blog/"
                        + "%E4%B8%AD%E6%96%87%20%E5%9B%BE.png");
        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(new MediaController(storageService)).build();

        mockMvc.perform(get(URI.create("/media/blog/%E4%B8%AD%E6%96%87%20%E5%9B%BE.png")))
                .andExpect(status().isFound())
                .andExpect(header().string("Location",
                        "https://pasion-blog-1304846545.cos.ap-shanghai.myqcloud.com/blog/"
                                + "%E4%B8%AD%E6%96%87%20%E5%9B%BE.png"));

        verify(storageService).resolveTargetUrl("blog/中文 图.png");
    }
}
