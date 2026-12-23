package com.yangsh.note.controller;

import com.yangsh.note.service.MarkdownRenderService;
import com.yangsh.note.service.NoteService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = PreviewController.class)
class PreviewControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private MarkdownRenderService markdownRenderService;

    @MockBean
    private NoteService noteService;

    @Test
    void previewEmptyBodyReturnsOk() throws Exception {
        when(markdownRenderService.render(isNull())).thenReturn("");

        mockMvc.perform(post("/api/preview")
                        .contentType(MediaType.parseMediaType("text/plain;charset=UTF-8"))
                        .content(new byte[0]))
                .andExpect(status().isOk());
    }

    @Test
    void previewRendersMarkdownFragmentWithUtf8() throws Exception {
        when(markdownRenderService.render(anyString())).thenReturn("<h1>标题</h1>");

        mockMvc.perform(post("/api/preview")
                        .contentType(MediaType.parseMediaType("text/plain;charset=UTF-8"))
                        .content("# 标题".getBytes(StandardCharsets.UTF_8)))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_HTML))
                .andExpect(content().string("<h1>标题</h1>"));
    }
}
