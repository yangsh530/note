package com.yangsh.note.controller;

import com.yangsh.note.model.ImportResult;
import com.yangsh.note.service.CategoryService;
import com.yangsh.note.service.NoteService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;
import java.util.Collections;

import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@WebMvcTest(controllers = ImportController.class)
class ImportControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private NoteService noteService;

    @MockBean
    private CategoryService categoryService;

    @Test
    void importPageShowsForm() throws Exception {
        when(categoryService.flatTree()).thenReturn(Collections.emptyList());

        mockMvc.perform(get("/import"))
                .andExpect(status().isOk())
                .andExpect(view().name("import"))
                .andExpect(model().attributeExists("categories"));
    }

    @Test
    void importPostsFilesAndRedirects() throws Exception {
        MockMultipartFile file = new MockMultipartFile("files", "hello.md", MediaType.TEXT_PLAIN_VALUE,
                "# hi".getBytes(StandardCharsets.UTF_8));
        when(noteService.importFiles(anyList(), eq(1L))).thenReturn(new ImportResult());

        mockMvc.perform(multipart("/import").file(file).param("categoryId", "1"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/import"));

        verify(noteService).importFiles(anyList(), eq(1L));
    }
}
